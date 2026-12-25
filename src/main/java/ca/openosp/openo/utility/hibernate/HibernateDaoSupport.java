package ca.openosp.openo.utility.hibernate;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.springframework.beans.factory.InitializingBean;

/**
 * Base class for DAOs that use the native Hibernate API (hbm.xml-mapped entities).
 *
 * <p>Replacement for Spring's {@code org.springframework.orm.hibernate5.support.HibernateDaoSupport}, which
 * Spring Framework 7 removed. It keeps the same bean contract (a {@code sessionFactory} property, autowired by
 * name in {@code applicationContext.xml}) and the same helpers, {@link #getHibernateTemplate()} and
 * {@link #currentSession()}, so existing DAOs only change their import.</p>
 *
 * @since 2026-12-25
 */
public abstract class HibernateDaoSupport implements InitializingBean {

    /**
     * Logger for subclasses, as Spring's DaoSupport provided.
     */
    protected final Log logger = LogFactory.getLog(getClass());

    private HibernateTemplate hibernateTemplate;

    /**
     * Sets the session factory and creates the template that uses it.
     *
     * @param sessionFactory SessionFactory the Hibernate session factory bean
     */
    public final void setSessionFactory(SessionFactory sessionFactory) {
        if (this.hibernateTemplate == null || sessionFactory != this.hibernateTemplate.getSessionFactory()) {
            this.hibernateTemplate = new HibernateTemplate(sessionFactory);
        }
    }

    /**
     * Returns the session factory this DAO uses.
     *
     * @return SessionFactory the session factory, or null before it is set
     */
    public final SessionFactory getSessionFactory() {
        return hibernateTemplate != null ? hibernateTemplate.getSessionFactory() : null;
    }

    /**
     * Sets the template explicitly instead of creating one from a session factory.
     *
     * @param hibernateTemplate HibernateTemplate the template to use
     */
    public final void setHibernateTemplate(HibernateTemplate hibernateTemplate) {
        this.hibernateTemplate = hibernateTemplate;
    }

    /**
     * Returns this DAO's template.
     *
     * @return HibernateTemplate the template, or null before a session factory is set
     */
    public final HibernateTemplate getHibernateTemplate() {
        return hibernateTemplate;
    }

    /**
     * Returns the session bound to the current transaction.
     *
     * @return Session the transaction's session
     * @throws org.hibernate.HibernateException if no transaction is active on this thread
     */
    protected final Session currentSession() {
        return getSessionFactory().getCurrentSession();
    }

    /**
     * Checks that a session factory or template was configured.
     *
     * @throws IllegalArgumentException if neither was set
     */
    @Override
    public final void afterPropertiesSet() {
        if (hibernateTemplate == null) {
            throw new IllegalArgumentException("'sessionFactory' or 'hibernateTemplate' is required");
        }
        initDao();
    }

    /**
     * Hook for subclasses that need initialization once properties are set. Does nothing by default.
     */
    protected void initDao() {
    }
}
