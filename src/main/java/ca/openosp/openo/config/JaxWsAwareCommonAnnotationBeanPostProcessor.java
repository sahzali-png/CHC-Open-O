//CHECKSTYLE:OFF
/**
 * Copyright (c) 2001-2002. Department of Family Medicine, McMaster University. All Rights Reserved.
 * This software is published under the GPL GNU General Public License.
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 * <p>
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 * <p>
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA 02111-1307, USA.
 * <p>
 * This software was written for the
 * Department of Family Medicine
 * McMaster University
 * Hamilton
 * Ontario, Canada
 */package ca.openosp.openo.config;

import org.springframework.context.annotation.CommonAnnotationBeanPostProcessor;

/**
 * Spring's {@code @Resource} processor, set to leave JAX-WS {@code WebServiceContext} fields alone.
 *
 * <p>The SOAP endpoints (see {@code ca.openosp.openo.webserv.AbstractWs}) declare
 * {@code @Resource WebServiceContext context}, which Apache CXF fills in per request. Spring Framework 5 and 6
 * skipped that type by default; Spring 7 does not, and fails at startup because no such bean exists. This
 * restores the old default. It is registered in {@code applicationContext.xml} under Spring's own bean name for
 * the processor, before any {@code annotation-config} or {@code component-scan}, so Spring uses it instead of
 * creating its own.</p>
 *
 * @since 2026-12-25
 */
public class JaxWsAwareCommonAnnotationBeanPostProcessor extends CommonAnnotationBeanPostProcessor {

    private static final long serialVersionUID = 1L;

    /**
     * Creates the processor with {@code jakarta.xml.ws.WebServiceContext} on its ignore list.
     */
    public JaxWsAwareCommonAnnotationBeanPostProcessor() {
        super();
        ignoreResourceType("jakarta.xml.ws.WebServiceContext");
    }
}
