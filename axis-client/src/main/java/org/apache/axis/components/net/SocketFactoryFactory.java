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
package org.apache.axis.components.net;

import java.util.Hashtable;

/**
 * Class SocketFactoryFactory
 */
public class SocketFactoryFactory {

    private static final Hashtable factories = new Hashtable();

    /**
     * Returns a copy of the environment's default socket factory.
     *
     * @param protocol Today this only supports "http" & "https".
     * @param attributes
     * @return SocketFactory
     */
    public static synchronized SocketFactory getFactory(String protocol,
                                                        Hashtable attributes) {
        SocketFactory theFactory = (SocketFactory) factories.get(protocol);

        if (theFactory == null) {
            if ("http".equalsIgnoreCase(protocol)) {
                theFactory = new DefaultSocketFactory(attributes);
            } else if ("https".equalsIgnoreCase(protocol)) {
                theFactory = new JSSESocketFactory(attributes);
            }

            if (theFactory != null) {
                factories.put(protocol, theFactory);
            }
        }
        return theFactory;
    }
}