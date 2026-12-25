package ca.openosp.openo.utility.hibernate;

import java.io.Serializable;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.hibernate.FlushMode;
import org.hibernate.Hibernate;
import org.hibernate.HibernateException;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.action.internal.DelayedPostInsertIdentifier;
import org.hibernate.engine.spi.SessionImplementor;
import org.hibernate.persister.entity.EntityPersister;
import org.hibernate.query.Query;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.InvalidDataAccessApiUsageException;
import org.springframework.orm.jpa.hibernate.HibernateExceptionTranslator;

/**
 * Helper for DAOs that use the native Hibernate API, keeping the behaviour of Spring's
 * {@code org.springframework.orm.hibernate5.HibernateTemplate}, which Spring Framework 7 removed.
 *
 * <p>Session handling matches the Spring 5 class. Inside a transaction, the session bound to that transaction
 * is used. With no transaction, a temporary session with {@link FlushMode#MANUAL} is opened for the one call and
 * closed afterwards, and write operations are refused, as Spring 5 did. Hibernate exceptions are translated to
 * Spring's {@link DataAccessException} hierarchy.</p>
 *
 * <p>Two Hibernate 7 differences are handled here, so callers do not change:</p>
 * <ul>
 *   <li>Positional parameters. Callers wrote {@code ?0, ?1, ...} and passed values in that order. Hibernate 7
 *   numbers JPA ordinal parameters from {@code ?1}, so labels are shifted by one when values are bound.</li>
 *   <li>{@code save}, {@code update}, {@code saveOrUpdate} and {@code delete} no longer exist on
 *   {@link Session}. They are implemented with {@code persist}, {@code merge} and {@code remove}.</li>
 * </ul>
 *
 * <p>Like the Spring class, an instance holds query settings ({@link #setMaxResults(int)}), so a template
 * shared by a singleton DAO is not safe to reconfigure from several threads at once.</p>
 *
 * @since 2026-12-25
 */
public class HibernateTemplate {

    private static final Pattern ORDINAL = Pattern.compile("\\?(\\d+)");

    private static final HibernateExceptionTranslator TRANSLATOR = new HibernateExceptionTranslator();

    private SessionFactory sessionFactory;

    private boolean checkWriteOperations = true;

    private int maxResults = 0;

    /**
     * Creates a template whose session factory is set later with {@link #setSessionFactory(SessionFactory)}, for
     * bean definitions that use property injection.
     */
    public HibernateTemplate() {
    }

    /**
     * Creates a template for a session factory.
     *
     * @param sessionFactory SessionFactory the Hibernate session factory
     */
    public HibernateTemplate(SessionFactory sessionFactory) {
        if (sessionFactory == null) {
            throw new IllegalArgumentException("sessionFactory is required");
        }
        this.sessionFactory = sessionFactory;
    }

    /**
     * Returns the session factory.
     *
     * @return SessionFactory the session factory
     */
    public SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    /**
     * Sets the session factory.
     *
     * @param sessionFactory SessionFactory the Hibernate session factory
     */
    public void setSessionFactory(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    /**
     * Whether writes are refused on a session opened outside a transaction ({@link FlushMode#MANUAL}), as Spring's
     * template did by default. Tests that write without a transaction turn this off.
     *
     * @param checkWriteOperations boolean true to refuse such writes (the default)
     */
    public void setCheckWriteOperations(boolean checkWriteOperations) {
        this.checkWriteOperations = checkWriteOperations;
    }

    /**
     * Returns whether writes outside a transaction are refused.
     *
     * @return boolean true if such writes are refused
     */
    public boolean isCheckWriteOperations() {
        return checkWriteOperations;
    }

    /**
     * Limits the rows returned by later queries from this template.
     *
     * @param maxResults int the row limit; 0 or less means no limit
     */
    public void setMaxResults(int maxResults) {
        this.maxResults = maxResults;
    }

    /**
     * Returns the row limit applied to queries.
     *
     * @return int the row limit; 0 means no limit
     */
    public int getMaxResults() {
        return maxResults;
    }

    /**
     * Runs a callback with a session.
     *
     * @param action HibernateCallback the work to run
     * @param <T>    the result type
     * @return T the callback's result
     * @throws DataAccessException if Hibernate reports an error
     */
    public <T> T execute(HibernateCallback<T> action) {
        return doExecute(action, false);
    }

    /**
     * Loads an entity by id.
     *
     * @param entityClass Class the entity type
     * @param id          Serializable the identifier
     * @param <T>         the entity type
     * @return T the entity, or null if no row has that id
     */
    public <T> T get(Class<T> entityClass, Serializable id) {
        return doExecute(session -> session.get(entityClass, id), false);
    }

    /**
     * Loads an entity by entity name and id.
     *
     * @param entityName String the mapped entity name
     * @param id         Serializable the identifier
     * @return Object the entity, or null if no row has that id
     */
    public Object get(String entityName, Serializable id) {
        return doExecute(session -> session.get(entityName, id), false);
    }

    /**
     * Runs an HQL query with positional parameters.
     *
     * @param queryString String HQL using {@code ?0, ?1, ...} placeholders in the order of {@code values}
     * @param values      Object... the parameter values; a Collection or array binds an {@code in (...)} list
     * @return List the query results
     */
    public List<?> find(String queryString, Object... values) {
        return doExecute(session -> {
            Query<?> query = session.createQuery(renumberOrdinals(queryString));
            applySettings(query);
            bindOrdinals(query, values);
            return query.list();
        }, false);
    }

    /**
     * Runs an HQL query with one named parameter.
     *
     * @param queryString String HQL using {@code :paramName}
     * @param paramName   String the parameter name
     * @param value       Object the value; a Collection or array binds an {@code in (...)} list
     * @return List the query results
     */
    public List<?> findByNamedParam(String queryString, String paramName, Object value) {
        return findByNamedParam(queryString, new String[]{paramName}, new Object[]{value});
    }

    /**
     * Runs an HQL query with named parameters.
     *
     * @param queryString String HQL using {@code :name} placeholders
     * @param paramNames  String[] the parameter names
     * @param values      Object[] the values, in the same order as the names
     * @return List the query results
     */
    public List<?> findByNamedParam(String queryString, String[] paramNames, Object[] values) {
        if (paramNames.length != values.length) {
            throw new IllegalArgumentException("Length of paramNames array must match length of values array");
        }
        return doExecute(session -> {
            Query<?> query = session.createQuery(queryString);
            applySettings(query);
            for (int i = 0; i < values.length; i++) {
                bindNamed(query, paramNames[i], values[i]);
            }
            return query.list();
        }, false);
    }

    /**
     * Runs a named query (declared in a mapping file) with positional parameters.
     *
     * @param queryName String the query name
     * @param values    Object... the parameter values, in placeholder order
     * @return List the query results
     */
    public List<?> findByNamedQuery(String queryName, Object... values) {
        return doExecute(session -> {
            Query<?> query = session.getNamedQuery(queryName);
            applySettings(query);
            bindNamedQueryOrdinals(query, values);
            return query.list();
        }, false);
    }

    /**
     * Runs an HQL update or delete statement.
     *
     * @param queryString String HQL using {@code ?0, ?1, ...} placeholders
     * @param values      Object... the parameter values
     * @return int the number of rows changed
     */
    public int bulkUpdate(String queryString, Object... values) {
        Integer updated = doExecute(session -> {
            Query<?> query = session.createQuery(renumberOrdinals(queryString));
            bindOrdinals(query, values);
            return query.executeUpdate();
        }, true);
        return updated == null ? 0 : updated;
    }

    /**
     * Inserts a new entity.
     *
     * @param entity Object a transient entity
     * @return Serializable the identifier assigned to it
     */
    public Serializable save(Object entity) {
        return doExecute(session -> {
            persistNow(session, entity);
            return (Serializable) session.getIdentifier(entity);
        }, true);
    }

    /**
     * Writes the state of a detached entity to the database.
     *
     * @param entity Object an entity that already exists in the database
     */
    public void update(Object entity) {
        doExecute(session -> {
            if (!session.contains(entity)) {
                session.merge(entity);
            }
            return null;
        }, true);
    }

    /**
     * Inserts the entity if it is new, otherwise writes its state, as Hibernate's former saveOrUpdate did.
     *
     * <p>Whether an entity is new is decided by Hibernate's own rules for its mapping (identifier
     * unsaved-value, version). A new entity is persisted, so the caller's instance receives the generated
     * identifier. An existing, detached entity is merged.</p>
     *
     * @param entity Object the entity
     */
    public void saveOrUpdate(Object entity) {
        doExecute(session -> {
            if (session.contains(entity)) {
                return null;
            }
            if (isTransient(session, entity)) {
                persistNow(session, entity);
            } else {
                session.merge(entity);
            }
            return null;
        }, true);
    }

    /**
     * Calls {@link #saveOrUpdate(Object)} for each entity.
     *
     * @param entities Collection the entities
     */
    public void saveOrUpdateAll(Collection<?> entities) {
        for (Object entity : entities) {
            saveOrUpdate(entity);
        }
    }

    /**
     * Deletes an entity, which may be detached.
     *
     * @param entity Object the entity
     */
    public void delete(Object entity) {
        doExecute(session -> {
            session.remove(session.contains(entity) ? entity : session.merge(entity));
            return null;
        }, true);
    }

    /**
     * Deletes each entity in a collection.
     *
     * @param entities Collection the entities
     */
    public void deleteAll(Collection<?> entities) {
        for (Object entity : entities) {
            delete(entity);
        }
    }

    /**
     * Merges the state of a detached entity into the session.
     *
     * @param entity Object the entity
     * @param <T>    the entity type
     * @return T the managed instance
     */
    public <T> T merge(T entity) {
        return doExecute(session -> session.merge(entity), true);
    }

    /**
     * Removes an entity from the session cache.
     *
     * @param entity Object the entity
     */
    public void evict(Object entity) {
        doExecute(session -> {
            session.evict(entity);
            return null;
        }, false);
    }

    /**
     * Loads a lazy proxy or collection.
     *
     * @param proxy Object the proxy or collection
     */
    public void initialize(Object proxy) {
        try {
            Hibernate.initialize(proxy);
        } catch (HibernateException e) {
            throw translate(e);
        }
    }

    /**
     * Flushes pending changes in the current session.
     */
    public void flush() {
        doExecute(session -> {
            session.flush();
            return null;
        }, true);
    }

    /**
     * Clears the current session's cache.
     */
    public void clear() {
        doExecute(session -> {
            session.clear();
            return null;
        }, false);
    }

    /**
     * Shifts {@code ?N} placeholders to {@code ?(N+1)} when the query numbers them from 0.
     *
     * @param hql String the query
     * @return String the query with placeholders numbered from 1
     */
    static String renumberOrdinals(String hql) {
        Matcher m = ORDINAL.matcher(hql);
        int min = Integer.MAX_VALUE;
        while (m.find()) {
            min = Math.min(min, Integer.parseInt(m.group(1)));
        }
        if (min != 0) {
            return hql;
        }
        m.reset();
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(out, "?" + (Integer.parseInt(m.group(1)) + 1));
        }
        m.appendTail(out);
        return out.toString();
    }

    private void applySettings(Query<?> query) {
        if (maxResults > 0) {
            query.setMaxResults(maxResults);
        }
    }

    private static void bindOrdinals(Query<?> query, Object[] values) {
        if (values == null) {
            return;
        }
        for (int i = 0; i < values.length; i++) {
            bindOrdinal(query, i + 1, values[i]);
        }
    }

    private static void bindNamedQueryOrdinals(Query<?> query, Object[] values) {
        if (values == null || values.length == 0) {
            return;
        }
        // Named queries in mapping files cannot be rewritten before parsing, so bind to the labels they use.
        int first = query.getParameterMetadata().getOrdinalParameterLabels().stream()
                .mapToInt(Integer::intValue).min().orElse(1);
        for (int i = 0; i < values.length; i++) {
            bindOrdinal(query, first + i, values[i]);
        }
    }

    private static void bindOrdinal(Query<?> query, int position, Object value) {
        if (value instanceof Collection) {
            query.setParameterList(position, (Collection<?>) value);
        } else if (value instanceof Object[]) {
            query.setParameterList(position, Arrays.asList((Object[]) value));
        } else {
            query.setParameter(position, value);
        }
    }

    private static void bindNamed(Query<?> query, String name, Object value) {
        if (value instanceof Collection) {
            query.setParameterList(name, (Collection<?>) value);
        } else if (value instanceof Object[]) {
            query.setParameterList(name, Arrays.asList((Object[]) value));
        } else {
            query.setParameter(name, value);
        }
    }

    /**
     * Persists a transient entity and runs its INSERT straight away when the id comes from the database.
     *
     * <p>Sessions from this template are bound to the Spring transaction but have no Hibernate transaction of
     * their own, so Hibernate 7 holds an IDENTITY insert back until the next flush, and the entity's id stays
     * null. Hibernate 5's {@code Session.save()} inserted at once, and callers read the id right after saving
     * (and queries in the same session expect to find the row). This runs the pending inserts so that still
     * holds; the insert uses the transaction's connection, so it commits or rolls back with it.</p>
     *
     * @param session Session the session to persist in
     * @param entity Object a transient entity
     */
    public static void persistNow(Session session, Object entity) {
        session.persist(entity);
        if (session.getIdentifier(entity) instanceof DelayedPostInsertIdentifier) {
            session.unwrap(SessionImplementor.class).getActionQueue().executeInserts();
        }
    }

    private static boolean isTransient(Session session, Object entity) {
        SessionImplementor si = session.unwrap(SessionImplementor.class);
        EntityPersister persister = si.getEntityPersister(null, entity);
        Boolean result = persister.isTransient(entity, si);
        if (result != null) {
            return result;
        }
        return persister.getIdentifier(entity, si) == null;
    }

    private <T> T doExecute(HibernateCallback<T> action, boolean write) {
        Session session = null;
        boolean isNew = false;
        try {
            session = sessionFactory.getCurrentSession();
        } catch (HibernateException noTransaction) {
            // No transaction on this thread: fall through to a temporary session, as Spring 5 did.
        }
        if (session == null) {
            session = sessionFactory.openSession();
            session.setHibernateFlushMode(FlushMode.MANUAL);
            isNew = true;
        }
        try {
            if (write && checkWriteOperations && session.getHibernateFlushMode() == FlushMode.MANUAL) {
                throw new InvalidDataAccessApiUsageException("Write operations are not allowed in read-only mode "
                        + "(FlushMode.MANUAL): run this call inside a transaction");
            }
            return action.doInHibernate(session);
        } catch (jakarta.persistence.PersistenceException e) {
            throw translate(e);
        } finally {
            if (isNew) {
                session.close();
            }
        }
    }

    private static RuntimeException translate(RuntimeException e) {
        DataAccessException translated = TRANSLATOR.translateExceptionIfPossible(e);
        return translated != null ? translated : e;
    }
}
