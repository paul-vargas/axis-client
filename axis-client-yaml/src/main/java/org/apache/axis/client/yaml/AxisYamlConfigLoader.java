package org.apache.axis.client.yaml;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeType;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.dataformat.yaml.YAMLParser;
import org.apache.axis.client.runtime.AxisClientConfig;
import org.apache.axis.client.runtime.AxisConfigurationException;
import org.apache.axis.client.runtime.AxisEndpointConfig;
import org.apache.axis.client.runtime.AxisInterceptorConfig;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Safe standalone YAML configuration loader using Jackson YAML.
 *
 * <ul>
 *   <li>Disallows YAML custom/Java tags ({@code !!}) and polymorphic typing.</li>
 *   <li>Performs strict structural validation with exact YAML paths in error messages.</li>
 *   <li>Resolves {@code ${VARIABLE:default}} and {@code ${VARIABLE}} placeholders.</li>
 *   <li>Produces the exact same {@link AxisClientConfig} model used by Spring Boot.</li>
 * </ul>
 */
public class AxisYamlConfigLoader {
    private static final Pattern PLACEHOLDER_PATTERN =
            Pattern.compile("\\$\\{([^:}]+)(?::([^}]*))?\\}");

    private static final Set<String> ALLOWED_AXIS_KEYS = Collections.unmodifiableSet(
            new HashSet<String>(Arrays.asList("clients", "interceptors"))
    );

    private static final Set<String> ALLOWED_CLIENT_KEYS = Collections.unmodifiableSet(
            new HashSet<String>(Arrays.asList(
                    "endpoint", "timeout-ms", "timeoutMs", "maintain-session", "maintainSession", "interceptors"
            ))
    );

    private final Function<String, String> propertyResolver;
    private final ObjectMapper yamlMapper;

    public AxisYamlConfigLoader() {
        this(defaultResolver());
    }

    public AxisYamlConfigLoader(Function<String, String> propertyResolver) {
        this.propertyResolver = propertyResolver != null ? propertyResolver : defaultResolver();
        YAMLFactory yamlFactory = YAMLFactory.builder()
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .build();
        this.yamlMapper = new ObjectMapper(yamlFactory);
    }

    private static Function<String, String> defaultResolver() {
        return new Function<String, String>() {
            @Override
            public String apply(String key) {
                String sys = System.getProperty(key);
                if (sys != null) {
                    return sys;
                }
                return System.getenv(key);
            }
        };
    }

    public AxisClientConfig load(Path path) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("path must not be null");
        }
        try (InputStream in = Files.newInputStream(path)) {
            return load(in);
        }
    }

    public AxisClientConfig loadFromClasspath(String resourcePath) throws IOException {
        if (resourcePath == null || resourcePath.trim().isEmpty()) {
            throw new IllegalArgumentException("resourcePath must not be blank");
        }
        String normalized = resourcePath.startsWith("/") ? resourcePath.substring(1) : resourcePath;
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = AxisYamlConfigLoader.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(normalized)) {
            if (in == null) {
                throw new AxisConfigurationException("classpath:" + normalized, "YAML resource not found on classpath");
            }
            return load(in);
        }
    }

    public AxisClientConfig load(InputStream in) throws IOException {
        if (in == null) {
            throw new IllegalArgumentException("InputStream must not be null");
        }
        return load(new InputStreamReader(in, StandardCharsets.UTF_8));
    }

    public AxisClientConfig load(Reader reader) throws IOException {
        if (reader == null) {
            throw new IllegalArgumentException("Reader must not be null");
        }
        StringBuilder sb = new StringBuilder();
        char[] buf = new char[4096];
        int read;
        while ((read = reader.read(buf)) != -1) {
            sb.append(buf, 0, read);
        }
        return parse(sb.toString());
    }

    public AxisClientConfig parse(String yamlContent) {
        validateRawYamlContent(yamlContent);
        rejectUnsafeTags(yamlContent);

        JsonNode rootNode = parseRootObject(yamlContent);
        JsonNode axisNode = extractAxisSection(rootNode);
        validateAllowedKeys(axisNode, ALLOWED_AXIS_KEYS, "axis");

        Map<String, AxisEndpointConfig> clients = parseClients(axisNode.get("clients"));
        Map<String, AxisInterceptorConfig> interceptors = parseInterceptors(axisNode.get("interceptors"));

        AxisClientConfig config = new AxisClientConfig(clients, interceptors);
        config.validate();
        return config;
    }

    private static void validateRawYamlContent(String yamlContent) {
        if (yamlContent == null || yamlContent.trim().isEmpty()) {
            throw new AxisConfigurationException("axis", "YAML content must not be empty");
        }
        boolean exceedsMaxSize = yamlContent.length() > 1024 * 1024;
        if (exceedsMaxSize) {
            throw new AxisConfigurationException("yaml", "YAML document exceeds maximum allowed size (1 MiB)");
        }
    }

    private JsonNode parseRootObject(String yamlContent) {
        JsonNode rootNode;
        try {
            rootNode = yamlMapper.readTree(yamlContent);
        } catch (JsonProcessingException e) {
            throw new AxisConfigurationException("yaml", "Invalid YAML syntax: " + e.getOriginalMessage(), e);
        } catch (IOException e) {
            throw new AxisConfigurationException("yaml", "Failed to read YAML: " + e.getMessage(), e);
        }

        boolean isEmptyDocument = rootNode == null || rootNode.isNull() || rootNode.isMissingNode();
        if (isEmptyDocument) {
            throw new AxisConfigurationException("axis", "YAML document is empty");
        }
        if (!rootNode.isObject()) {
            throw new AxisConfigurationException("yaml", "YAML root must be a mapping/object");
        }
        return rootNode;
    }

    private static JsonNode extractAxisSection(JsonNode rootNode) {
        JsonNode axisNode = rootNode.get("axis");
        if (axisNode == null || axisNode.isNull()) {
            throw new AxisConfigurationException("axis", "Missing required root 'axis' section");
        }
        if (!axisNode.isObject()) {
            throw new AxisConfigurationException("axis", "'axis' must be a mapping/object");
        }
        return axisNode;
    }

    private static final Set<String> SAFE_YAML_TAGS = Collections.unmodifiableSet(
            new HashSet<String>(Arrays.asList(
                    "tag:yaml.org,2002:str",
                    "tag:yaml.org,2002:int",
                    "tag:yaml.org,2002:float",
                    "tag:yaml.org,2002:bool",
                    "tag:yaml.org,2002:null",
                    "tag:yaml.org,2002:seq",
                    "tag:yaml.org,2002:map"
            ))
    );

    private void rejectUnsafeTags(String yamlContent) {
        try (YAMLParser parser = (YAMLParser) yamlMapper.getFactory().createParser(yamlContent)) {
            JsonToken token;
            while ((token = parser.nextToken()) != null) {
                if (token == JsonToken.VALUE_STRING || token == JsonToken.START_OBJECT || token == JsonToken.START_ARRAY) {
                    String typeId = parser.getTypeId() == null ? null : String.valueOf(parser.getTypeId());
                    if (typeId != null && !SAFE_YAML_TAGS.contains(typeId)) {
                        throw new AxisConfigurationException(
                                "yaml",
                                "YAML custom/Java tags are forbidden for security reasons: " + typeId);
                    }
                }
            }
        } catch (AxisConfigurationException e) {
            throw e;
        } catch (IOException e) {
            throw new AxisConfigurationException("yaml", "Invalid YAML syntax: " + e.getMessage(), e);
        }
    }

    private Map<String, AxisEndpointConfig> parseClients(JsonNode clientsNode) {
        Map<String, AxisEndpointConfig> result = new LinkedHashMap<String, AxisEndpointConfig>();
        if (clientsNode == null || clientsNode.isNull()) {
            return result;
        }
        if (!clientsNode.isObject()) {
            throw new AxisConfigurationException("axis.clients", "'axis.clients' must be a mapping/object");
        }

        Iterator<Map.Entry<String, JsonNode>> fields = clientsNode.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            String clientName = entry.getKey();
            result.put(clientName, parseClientEntry("axis.clients." + clientName, entry.getValue()));
        }
        return result;
    }

    private AxisEndpointConfig parseClientEntry(String basePath, JsonNode clientNode) {
        if (clientNode == null || !clientNode.isObject()) {
            throw new AxisConfigurationException(basePath, "Client configuration must be a mapping/object");
        }
        validateAllowedKeys(clientNode, ALLOWED_CLIENT_KEYS, basePath);

        AxisEndpointConfig endpointConfig = new AxisEndpointConfig();
        if (clientNode.has("endpoint")) {
            endpointConfig.setEndpoint(readString(clientNode.get("endpoint"), basePath + ".endpoint"));
        }

        String timeoutKey = resolvePresentKey(clientNode, "timeout-ms", "timeoutMs");
        if (timeoutKey != null) {
            endpointConfig.setTimeoutMs(readInt(clientNode.get(timeoutKey), basePath + "." + timeoutKey));
        }

        String sessionKey = resolvePresentKey(clientNode, "maintain-session", "maintainSession");
        if (sessionKey != null) {
            endpointConfig.setMaintainSession(readBoolean(clientNode.get(sessionKey), basePath + "." + sessionKey));
        }

        if (clientNode.has("interceptors")) {
            endpointConfig.setInterceptors(parseClientInterceptorList(
                    clientNode.get("interceptors"), basePath + ".interceptors"));
        }
        return endpointConfig;
    }

    private static String resolvePresentKey(JsonNode node, String primaryKey, String alternateKey) {
        if (hasNonNullField(node, primaryKey)) {
            return primaryKey;
        }
        if (hasNonNullField(node, alternateKey)) {
            return alternateKey;
        }
        return null;
    }

    private static boolean hasNonNullField(JsonNode node, String key) {
        return node.has(key) && !node.get(key).isNull();
    }

    private List<String> parseClientInterceptorList(JsonNode interceptorsNode, String interceptorsPath) {
        if (!interceptorsNode.isArray()) {
            throw new AxisConfigurationException(interceptorsPath, "Must be a list of registered interceptor names");
        }
        List<String> names = new ArrayList<String>();
        for (int i = 0; i < interceptorsNode.size(); i++) {
            names.add(readString(interceptorsNode.get(i), interceptorsPath + "[" + i + "]"));
        }
        return names;
    }

    private Map<String, AxisInterceptorConfig> parseInterceptors(JsonNode interceptorsNode) {
        Map<String, AxisInterceptorConfig> result = new LinkedHashMap<String, AxisInterceptorConfig>();
        if (interceptorsNode == null || interceptorsNode.isNull()) {
            return result;
        }
        if (!interceptorsNode.isObject()) {
            throw new AxisConfigurationException("axis.interceptors", "'axis.interceptors' must be a mapping/object");
        }

        Iterator<Map.Entry<String, JsonNode>> fields = interceptorsNode.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            String name = entry.getKey();
            result.put(name, parseInterceptorEntry("axis.interceptors." + name, entry.getValue()));
        }
        return result;
    }

    private AxisInterceptorConfig parseInterceptorEntry(String basePath, JsonNode node) {
        if (node == null || !node.isObject()) {
            throw new AxisConfigurationException(basePath, "Interceptor configuration must be a mapping/object");
        }

        boolean enabled = true;
        Map<String, Object> properties = new LinkedHashMap<String, Object>();

        Iterator<Map.Entry<String, JsonNode>> propFields = node.fields();
        while (propFields.hasNext()) {
            Map.Entry<String, JsonNode> prop = propFields.next();
            String key = prop.getKey();
            String propPath = basePath + "." + key;
            JsonNode valueNode = prop.getValue();
            if ("enabled".equals(key)) {
                enabled = readBoolean(valueNode, propPath);
            } else {
                properties.put(key, convertValue(valueNode, propPath));
            }
        }
        return new AxisInterceptorConfig(enabled, properties);
    }

    private void validateAllowedKeys(JsonNode node, Set<String> allowedKeys, String basePath) {
        Iterator<String> fieldNames = node.fieldNames();
        while (fieldNames.hasNext()) {
            String key = fieldNames.next();
            if (!allowedKeys.contains(key)) {
                throw new AxisConfigurationException(
                        basePath + "." + key,
                        "Unknown configuration key '" + key + "'");
            }
        }
    }

    private Object convertValue(JsonNode node, String path) {
        if (node == null || node.isNull()) {
            return null;
        }
        JsonNodeType type = node.getNodeType();
        switch (type) {
            case STRING:
                return resolvePlaceholders(node.asText(), path);
            case NUMBER:
                return node.numberValue();
            case BOOLEAN:
                return Boolean.valueOf(node.booleanValue());
            case ARRAY:
                return convertArray(node, path);
            case OBJECT:
                return convertObject(node, path);
            default:
                throw new AxisConfigurationException(path, "Unsupported YAML value type: " + type);
        }
    }

    private List<Object> convertArray(JsonNode arrayNode, String path) {
        List<Object> list = new ArrayList<Object>();
        for (int i = 0; i < arrayNode.size(); i++) {
            list.add(convertValue(arrayNode.get(i), path + "[" + i + "]"));
        }
        return list;
    }

    private Map<String, Object> convertObject(JsonNode objectNode, String path) {
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        Iterator<Map.Entry<String, JsonNode>> fields = objectNode.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            map.put(entry.getKey(), convertValue(entry.getValue(), path + "." + entry.getKey()));
        }
        return map;
    }

    private String readString(JsonNode node, String path) {
        if (node == null || node.isNull() || !node.isValueNode()) {
            throw new AxisConfigurationException(path, "Expected a scalar string value");
        }
        return resolvePlaceholders(node.asText(), path);
    }

    private int readInt(JsonNode node, String path) {
        if (node == null || node.isNull()) {
            throw new AxisConfigurationException(path, "Expected an integer value");
        }
        if (node.isInt() || node.isLong()) {
            return node.intValue();
        }
        if (node.isTextual()) {
            String resolved = resolvePlaceholders(node.asText(), path);
            try {
                return Integer.parseInt(resolved.trim());
            } catch (NumberFormatException e) {
                throw new AxisConfigurationException(path, "Invalid integer value '" + resolved + "'", e);
            }
        }
        throw new AxisConfigurationException(path, "Expected an integer value");
    }

    private boolean readBoolean(JsonNode node, String path) {
        if (node == null || node.isNull()) {
            throw new AxisConfigurationException(path, "Expected a boolean value");
        }
        if (node.isBoolean()) {
            return node.booleanValue();
        }
        if (node.isTextual()) {
            String resolved = resolvePlaceholders(node.asText(), path).trim();
            if ("true".equalsIgnoreCase(resolved)) {
                return true;
            }
            if ("false".equalsIgnoreCase(resolved)) {
                return false;
            }
            throw new AxisConfigurationException(path, "Invalid boolean value '" + resolved + "'");
        }
        throw new AxisConfigurationException(path, "Expected a boolean value");
    }

    private String resolvePlaceholders(String raw, String path) {
        if (raw == null || raw.indexOf("${") < 0) {
            return raw;
        }
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(raw);
        StringBuffer sb = new StringBuffer();
        while (matcher.find()) {
            String varName = matcher.group(1);
            String defaultVal = matcher.group(2);
            String resolved = propertyResolver.apply(varName);
            if (resolved == null) {
                if (defaultVal != null) {
                    resolved = defaultVal;
                } else {
                    throw new AxisConfigurationException(
                            path,
                            "Missing required environment/system property '" + varName + "'");
                }
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(resolved));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
