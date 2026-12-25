/**
 * Copyright (c) 2026. OpenO EMR contributors. All Rights Reserved.
 * This software is published under the GPL GNU General Public License.
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA 02110-1301, USA.
 */
package ca.openosp.openo.utility;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.apache.logging.log4j.Logger;
import org.jdom2.input.SAXBuilder;
import org.xml.sax.SAXNotRecognizedException;
import org.xml.sax.SAXNotSupportedException;

/**
 * Factories for XML parsers that are safe against XML External Entity (XXE) attacks.
 * <p>
 * Every parser returned here refuses to fetch external entities, external DTDs and XInclude
 * documents, so a crafted file cannot read local files or make the server call other hosts.
 * Inline {@code <!DOCTYPE>} declarations are still accepted, because some bundled configuration
 * files and partner messages carry one; JAXP secure processing caps entity expansion.
 * <p>
 * Use these instead of {@code DocumentBuilderFactory.newInstance()},
 * {@code SAXParserFactory.newInstance()} or {@code new SAXBuilder()} whenever the XML may come from
 * outside the application: uploads, lab feeds, messages, or files an administrator can replace.
 *
 * @since 2026-12-25
 */
public final class XmlSecurityUtils {

    private static final Logger logger = MiscUtils.getLogger();

    private static final String EXTERNAL_GENERAL_ENTITIES = "http://xml.org/sax/features/external-general-entities";
    private static final String EXTERNAL_PARAMETER_ENTITIES = "http://xml.org/sax/features/external-parameter-entities";
    private static final String LOAD_EXTERNAL_DTD = "http://apache.org/xml/features/nonvalidating/load-external-dtd";

    private XmlSecurityUtils() {
    }

    /**
     * Creates a DOM parser factory with external entities, external DTDs and XInclude turned off.
     *
     * @return DocumentBuilderFactory a new hardened factory; callers may still set namespace awareness etc.
     * @throws IllegalStateException if the XML parser on the classpath cannot be hardened
     */
    public static DocumentBuilderFactory newDocumentBuilderFactory() {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        try {
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature(EXTERNAL_GENERAL_ENTITIES, false);
            factory.setFeature(EXTERNAL_PARAMETER_ENTITIES, false);
            factory.setFeature(LOAD_EXTERNAL_DTD, false);
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("XML parser cannot be configured to block external entities", e);
        }
        setAttributeIfSupported(factory, XMLConstants.ACCESS_EXTERNAL_DTD);
        setAttributeIfSupported(factory, XMLConstants.ACCESS_EXTERNAL_SCHEMA);
        factory.setXIncludeAware(false);
        return factory;
    }

    /**
     * Creates a SAX parser factory with external entities, external DTDs and XInclude turned off.
     *
     * @return SAXParserFactory a new hardened factory
     * @throws IllegalStateException if the XML parser on the classpath cannot be hardened
     */
    public static SAXParserFactory newSAXParserFactory() {
        SAXParserFactory factory = SAXParserFactory.newInstance();
        try {
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature(EXTERNAL_GENERAL_ENTITIES, false);
            factory.setFeature(EXTERNAL_PARAMETER_ENTITIES, false);
            factory.setFeature(LOAD_EXTERNAL_DTD, false);
        } catch (ParserConfigurationException | SAXNotRecognizedException | SAXNotSupportedException e) {
            throw new IllegalStateException("XML parser cannot be configured to block external entities", e);
        }
        factory.setXIncludeAware(false);
        return factory;
    }

    /**
     * Creates a JDOM2 builder with external entities and external DTDs turned off.
     *
     * @return SAXBuilder a new hardened JDOM2 builder
     */
    public static SAXBuilder newSAXBuilder() {
        SAXBuilder builder = new SAXBuilder();
        builder.setFeature(EXTERNAL_GENERAL_ENTITIES, false);
        builder.setFeature(EXTERNAL_PARAMETER_ENTITIES, false);
        builder.setFeature(LOAD_EXTERNAL_DTD, false);
        return builder;
    }

    /**
     * Sets a JAXP 1.5 access attribute to "no protocols allowed", if the parser supports it.
     * Xerces 2.12 does not, and relies on the features set above instead.
     *
     * @param factory DocumentBuilderFactory the factory to configure
     * @param attribute String the JAXP attribute name
     */
    private static void setAttributeIfSupported(DocumentBuilderFactory factory, String attribute) {
        try {
            factory.setAttribute(attribute, "");
        } catch (IllegalArgumentException e) {
            logger.debug("XML parser does not support attribute " + attribute);
        }
    }
}
