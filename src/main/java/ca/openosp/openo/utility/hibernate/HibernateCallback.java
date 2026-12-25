package ca.openosp.openo.utility.hibernate;

import org.hibernate.HibernateException;
import org.hibernate.Session;

/**
 * Callback for code that works directly with a Hibernate {@link Session} through
 * {@link HibernateTemplate#execute(HibernateCallback)}.
 *
 * <p>Replacement for Spring's {@code org.springframework.orm.hibernate5.HibernateCallback}, which Spring
 * Framework 7 removed together with the rest of its native Hibernate 5 template support.</p>
 *
 * @param <T> the result type
 * @since 2026-12-25
 */
@FunctionalInterface
public interface HibernateCallback<T> {

    /**
     * Runs work against an open session.
     *
     * @param session Session the session to use; it must not be closed by the callback
     * @return T the callback's result, may be null
     * @throws HibernateException if Hibernate reports an error; it is translated by the template
     */
    T doInHibernate(Session session) throws HibernateException;
}
