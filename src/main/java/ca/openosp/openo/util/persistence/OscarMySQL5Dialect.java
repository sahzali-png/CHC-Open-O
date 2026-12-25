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
 */
package ca.openosp.openo.util.persistence;

import org.hibernate.dialect.MySQLDialect;

/**
 * MySQL/MariaDB dialect used by OpenO EMR, configured through {@code hibernate.dialect} in
 * {@code oscar_mcmaster.properties}.
 *
 * <p>Under Hibernate 5 this class extended {@code MySQL5Dialect} and registered mappings for
 * {@link java.sql.Types#LONGVARBINARY} and {@link java.sql.Types#LONGVARCHAR}, which that dialect lacked.
 * Hibernate 7's {@link MySQLDialect} maps both types itself and removed {@code registerHibernateType}, so the
 * class now only keeps the configured name working.</p>
 *
 * @since 2025-08-29
 */
public class OscarMySQL5Dialect extends MySQLDialect {

    /**
     * Creates the dialect with Hibernate's defaults for MySQL.
     */
    public OscarMySQL5Dialect() {
        super();
    }

}
