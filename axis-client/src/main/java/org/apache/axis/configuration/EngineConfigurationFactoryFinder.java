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

import org.apache.axis.EngineConfigurationFactory;

/**
 * Programmatic factory accessor for the default Axis client configuration.
 * Dynamic SPI/ServiceLoader/classpath discovery has been removed.
 */
public class EngineConfigurationFactoryFinder
{
    private EngineConfigurationFactoryFinder() {
    }

    public static EngineConfigurationFactory newFactory(final Object obj) {
        return EngineConfigurationFactoryDefault.newFactory(obj);
    }

    public static EngineConfigurationFactory newFactory() {
        return newFactory(null);
    }
}