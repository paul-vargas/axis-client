package org.apache.axis.client.runtime;

import org.apache.axis.AxisFault;
import org.apache.axis.Message;
import org.apache.axis.MessageContext;
import org.apache.axis.client.Call;
import org.apache.axis.transport.http.HTTPConstants;

import javax.xml.namespace.QName;
import java.util.Collections;
import java.util.Hashtable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Controlled exchange view passed to {@link AxisClientInterceptor} callbacks.
 * Exposes request/response messages, {@link MessageContext}, {@link Call},
 * endpoint, operation/SOAPAction, timeout, custom attributes, and SOAP/transport faults.
 */
public class AxisClientExchange {
    private final String clientName;
    private final MessageContext messageContext;
    private final Call call;
    private final Map<String, AxisInterceptorConfig> interceptorConfigs;
    private final Map<String, Object> attributes = new LinkedHashMap<String, Object>();
    private final long startedAtNanos;

    private AxisFault soapFault;
    private Throwable failure;

    public AxisClientExchange(String clientName,
                              MessageContext messageContext,
                              Call call,
                              Map<String, AxisInterceptorConfig> interceptorConfigs) {
        this.clientName = clientName;
        this.messageContext = messageContext;
        this.call = call;
        this.interceptorConfigs = interceptorConfigs == null
                ? Collections.<String, AxisInterceptorConfig>emptyMap()
                : Collections.unmodifiableMap(interceptorConfigs);
        this.startedAtNanos = System.nanoTime();
    }

    public String getClientName() {
        return clientName;
    }

    public MessageContext getMessageContext() {
        return messageContext;
    }

    public Call getCall() {
        return call;
    }

    public Message getRequestMessage() {
        return messageContext == null ? null : messageContext.getRequestMessage();
    }

    public void setRequestMessage(Message requestMessage) {
        if (messageContext != null) {
            messageContext.setRequestMessage(requestMessage);
        }
    }

    public Message getResponseMessage() {
        return messageContext == null ? null : messageContext.getResponseMessage();
    }

    public String getEndpoint() {
        if (messageContext != null) {
            String url = messageContext.getStrProp(MessageContext.TRANS_URL);
            if (url != null) {
                return url;
            }
        }
        return call != null ? call.getTargetEndpointAddress() : null;
    }

    public QName getOperationName() {
        if (call != null && call.getOperationName() != null) {
            return call.getOperationName();
        }
        if (messageContext != null && messageContext.getOperation() != null) {
            return messageContext.getOperation().getElementQName();
        }
        return null;
    }

    public String getSoapAction() {
        if (messageContext != null && messageContext.useSOAPAction()) {
            return messageContext.getSOAPActionURI();
        }
        if (call != null && call.useSOAPAction()) {
            return call.getSOAPActionURI();
        }
        return null;
    }

    public Integer getTimeoutMs() {
        if (messageContext != null) {
            return Integer.valueOf(messageContext.getTimeout());
        }
        if (call != null) {
            return call.getTimeout();
        }
        return null;
    }

    public long getElapsedMillis() {
        return (System.nanoTime() - startedAtNanos) / 1_000_000L;
    }

    public AxisInterceptorConfig getInterceptorConfig(String name) {
        return interceptorConfigs.get(name);
    }

    public Map<String, Object> getAttributes() {
        return Collections.unmodifiableMap(attributes);
    }

    public Object getAttribute(String key) {
        return attributes.get(key);
    }

    public void setAttribute(String key, Object value) {
        attributes.put(key, value);
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> getRequestHeaders() {
        if (messageContext == null) {
            return Collections.emptyMap();
        }
        Object existing = messageContext.getProperty(HTTPConstants.REQUEST_HEADERS);
        if (existing instanceof Map) {
            return Collections.unmodifiableMap((Map<String, String>) existing);
        }
        return Collections.emptyMap();
    }

    public void setRequestHeader(String name, String value) {
        if (messageContext == null || name == null || value == null) {
            return;
        }
        Hashtable<String, String> headers = resolveOrCreateRequestHeaders();
        headers.put(name, value);
    }

    @SuppressWarnings("unchecked")
    private Hashtable<String, String> resolveOrCreateRequestHeaders() {
        Object existing = messageContext.getProperty(HTTPConstants.REQUEST_HEADERS);
        if (existing instanceof Hashtable) {
            return (Hashtable<String, String>) existing;
        }
        Hashtable<String, String> headers = (existing instanceof Map)
                ? new Hashtable<String, String>((Map<String, String>) existing)
                : new Hashtable<String, String>();
        messageContext.setProperty(HTTPConstants.REQUEST_HEADERS, headers);
        return headers;
    }

    public AxisFault getSoapFault() {
        return soapFault;
    }

    public void setSoapFault(AxisFault soapFault) {
        this.soapFault = soapFault;
    }

    public Throwable getFailure() {
        return failure != null ? failure : soapFault;
    }

    public void setFailure(Throwable failure) {
        this.failure = failure;
    }
}
