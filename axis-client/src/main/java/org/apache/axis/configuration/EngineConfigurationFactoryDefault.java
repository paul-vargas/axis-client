/*
 * Copyright 2002-2004 The Apache Software Foundation.
 * 
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * 
 *      http://www.apache.org/licenses/LICENSE-2.0
 * 
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.axis.configuration;

import org.apache.axis.EngineConfiguration;
import org.apache.axis.EngineConfigurationFactory;

/**
 * Default programmatic implementation of {@link EngineConfigurationFactory}
 * for the Axis client runtime. WSDD file discovery is intentionally removed.
 */
public class EngineConfigurationFactoryDefault
    implements EngineConfigurationFactory
{
    public static EngineConfigurationFactory newFactory(Object param) {
        if (param != null) {
            return null;
        }
        return new EngineConfigurationFactoryDefault();
    }

    protected EngineConfigurationFactoryDefault() {
    }

    /**
     * Get a default programmatic client engine configuration.
     *
     * @return a client EngineConfiguration
     */
    public EngineConfiguration getClientEngineConfig() {
        return new BasicClientConfig();
    }

    /**
     * Get a default server engine configuration.
     *
     * @return null (client-only runtime)
     */
    public EngineConfiguration getServerEngineConfig() {
        return null;
    }
}