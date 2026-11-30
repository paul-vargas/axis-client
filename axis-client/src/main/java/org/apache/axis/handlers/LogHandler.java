/*
 * Copyright 2001-2004 The Apache Software Foundation.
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

package org.apache.axis.handlers ;

import org.apache.axis.AxisFault;
import org.apache.axis.Message;
import org.apache.axis.MessageContext;
import org.apache.axis.components.logger.LogFactory;
import org.apache.axis.utils.Messages;
import org.slf4j.Logger;

/**
 * A handler that logs SOAP request and response messages through SLF4J when
 * the logger is enabled at TRACE level.
 *
 * To use this, deploy it either in both the request and response flows
 * (global, service, or transport) or in just the response flow.  If deployed
 * in both places, you'll also get an elapsed time indication, which can be
 * handy for debugging.
 *
 * @author Doug Davis (dug@us.ibm.com)
 * @author Glen Daniels (gdaniels@apache.org)
 */
public class LogHandler extends BasicHandler {
    protected static Logger log =
        LogFactory.getLog(LogHandler.class.getName());

    long start = -1;

    public void init() {
        super.init();
        if (!log.isTraceEnabled()) {
            log.warn("LogHandler is configured, but TRACE is disabled for "
                    + "org.apache.axis.handlers.LogHandler; SOAP messages "
                    + "will not be logged.");
        }
    }

    public void invoke(MessageContext msgContext) throws AxisFault {
        log.debug("Enter: LogHandler::invoke");
        if (msgContext.getPastPivot() == false) {
           start = System.currentTimeMillis();
        } else {
            logMessages(msgContext);
        }
        log.debug("Exit: LogHandler::invoke");
    }

    private void logMessages(MessageContext msgContext) throws AxisFault {
        if (!log.isTraceEnabled()) {
            return;
        }

        try {
            Message inMsg = msgContext.getRequestMessage();
            Message outMsg = msgContext.getResponseMessage();

            log.trace("========== AXIS SOAP MESSAGE START ==========");
            if (start != -1) {
                log.trace(Messages.getMessage("elapsed00",
                        "" + (System.currentTimeMillis() - start)));
            }
            log.trace(Messages.getMessage("inMsg00",
                    inMsg == null ? "null" : inMsg.getSOAPPartAsString()));
            log.trace(Messages.getMessage("outMsg00",
                    outMsg == null ? "null" : outMsg.getSOAPPartAsString()));
            log.trace("========== AXIS SOAP MESSAGE END ==========");
        } catch( Exception e ) {
            log.error( Messages.getMessage("exception00"), e );
            throw AxisFault.makeFault(e);
        }
    }

    public void onFault(MessageContext msgContext) {
        try {
            logMessages(msgContext);
        } catch (AxisFault axisFault) {
            log.error(Messages.getMessage("exception00"), axisFault);
        }
    }
};
