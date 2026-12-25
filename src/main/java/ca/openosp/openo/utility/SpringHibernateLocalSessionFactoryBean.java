//CHECKSTYLE:OFF
/**
 * Copyright (c) 2005-2012. Centre for Research on Inner City Health, St. Michael's Hospital, Toronto. All Rights Reserved.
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
 * This software was written for
 * Centre for Research on Inner City Health, St. Michael's Hospital,
 * Toronto, Ontario, Canada
 */

package ca.openosp.openo.utility;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import org.apache.logging.log4j.Logger;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.springframework.orm.jpa.hibernate.LocalSessionFactoryBean;
import org.springframework.orm.jpa.hibernate.LocalSessionFactoryBuilder;

/**
 * Hibernate {@link SessionFactory} bean that tracks every {@link Session} opened with
 * {@link SessionFactory#openSession()} on the current thread, so that {@link DbConnectionFilter} can close
 * sessions that application code forgot to close at the end of each request.
 *
 * <p>The factory returned to Spring is a dynamic proxy around Hibernate's own factory: every call is passed
 * through unchanged except {@code openSession()}, whose result is recorded. A proxy is used instead of a
 * hand-written delegate so that methods Hibernate adds to the {@link SessionFactory} interface keep working
 * (the previous hand-written class returned {@code null} for many of them).</p>
 *
 * @since 2025-08-29
 */
public class SpringHibernateLocalSessionFactoryBean extends LocalSessionFactoryBean {

    private static final Logger logger = MiscUtils.getLogger();

    /**
     * Stack trace captured when each tracked session was opened, for diagnosing session leaks.
     */
    public static final Map<Session, StackTraceElement[]> debugMap =
            Collections.synchronizedMap(new WeakHashMap<Session, StackTraceElement[]>());

    // A weak "set" of the sessions opened on this thread; the map values are unused.
    private static final ThreadLocal<WeakHashMap<Session, Object>> sessions = new ThreadLocal<>();

    /**
     * Records a newly opened session so it can be closed by {@link #releaseThreadSessions()}.
     *
     * @param session Session the session that was just opened
     * @return Session the same session
     */
    public static Session trackSession(Session session) {
        debugMap.put(session, Thread.currentThread().getStackTrace());

        WeakHashMap<Session, Object> map = sessions.get();
        if (map == null) {
            map = new WeakHashMap<>();
            sessions.set(map);
        }
        map.put(session, null);
        return session;
    }

    /**
     * Closes every session opened on the current thread through {@code openSession()} that is still open.
     */
    public static void releaseThreadSessions() {
        try {
            WeakHashMap<Session, Object> map = sessions.get();
            if (map != null) {
                for (Session session : map.keySet()) {
                    try {
                        if (session.isOpen()) {
                            session.close();
                            logger.warn("Found lingering hibernate session. Closing session now.");
                        }
                    } catch (Exception e) {
                        logger.error("Error closing hibernate session. (single instance)", e);
                    }
                }
                sessions.remove();
            }
        } catch (Exception e) {
            logger.error("Error closing hibernate sessions. (outter loop)", e);
        }
    }

    /**
     * Wraps a session factory so that sessions it opens are tracked.
     *
     * @param sessionFactory SessionFactory Hibernate's session factory
     * @return SessionFactory a proxy implementing {@link SessionFactoryImplementor}
     */
    public static SessionFactory tracking(SessionFactory sessionFactory) {
        final SessionFactoryImplementor target = sessionFactory.unwrap(SessionFactoryImplementor.class);
        InvocationHandler handler = (proxy, method, args) -> invoke(target, method, args);
        return (SessionFactory) Proxy.newProxyInstance(SpringHibernateLocalSessionFactoryBean.class.getClassLoader(),
                new Class<?>[]{SessionFactoryImplementor.class}, handler);
    }

    private static Object invoke(SessionFactoryImplementor target, Method method, Object[] args) throws Throwable {
        try {
            Object result = method.invoke(target, args);
            if ("openSession".equals(method.getName()) && method.getParameterCount() == 0) {
                return trackSession((Session) result);
            }
            return result;
        } catch (InvocationTargetException e) {
            throw e.getTargetException();
        }
    }

    @Override
    protected SessionFactory buildSessionFactory(LocalSessionFactoryBuilder sfb) {
        return tracking(super.buildSessionFactory(sfb));
    }
}
