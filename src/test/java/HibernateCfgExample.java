import com.endava.hibernate.Product;
import com.endava.hibernate.UserAccount;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Root;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HibernateCfgExample {

    private static SessionFactory sf;

    @BeforeAll
    static void setup() {
        sf = new Configuration().configure().buildSessionFactory();
    }

    @AfterAll
    static void tearDown() {
        if (sf != null) sf.close();
    }

    // 1) SQL
    @Test
    void sql_nativeQueryProductsAbovePrice() {
        try (Session session = sf.openSession()) {
            String sql = "select * from products where price > 20";
            List<Product> pricey = session.createNativeQuery(sql, Product.class)
                    .getResultList();

            assertFalse(pricey.isEmpty());
            assertTrue(pricey.stream().anyMatch(p -> "Monitor".equals(p.getName())));
        }
    }

    // 2) HQL
    @Test
    void hql_findUserByEmail() {
        try (Session session = sf.openSession()) {
            Transaction tx = session.beginTransaction();
            UserAccount alice = createUser(session, "hql-alice-" + System.nanoTime());
            tx.commit();

            String hql = "from UserAccount u where u.email = :email";
            UserAccount found = session.createQuery(hql, UserAccount.class)
                    .setParameter("email", alice.getEmail())
                    .uniqueResult();

            assertNotNull(found);
            assertEquals(alice.getUsername(), found.getUsername());
        }
    }

    // 3) Transactions
    @Test
    void tx_basicPersistAndCommit() {
        try (Session session = sf.openSession()) {
            Transaction tx = session.beginTransaction();

            UserAccount dan = createUser(session, "tx-daniela-" + System.nanoTime());
            Product p1 = new Product("Monitor", new BigDecimal("129.90"), dan);
            Product p2 = new Product("Mouse",   new BigDecimal("19.90"),  dan);
            session.persist(p1);
            session.persist(p2);

            tx.commit();

            assertNotNull(dan.getId());
            assertNotNull(p1.getId());
            assertNotNull(p2.getId());
        }
    }

    // 4) Criteria API with join (write tx, then a read tx)
    @Test
    void criteria_joinProductsByOwnerEmail() {
        try (Session session = sf.openSession()) {
            Transaction tx = session.beginTransaction();

            UserAccount bob = createUser(session, "crit-bob-" + System.nanoTime());
            session.persist(new Product("Keyboard", new BigDecimal("49.99"), bob));
            session.persist(new Product("Mouse",    new BigDecimal("19.99"), bob));

            tx.commit();

            Transaction tx2 = session.beginTransaction();
            CriteriaBuilder cb = session.getCriteriaBuilder();
            CriteriaQuery<Product> cq = cb.createQuery(Product.class);
            Root<Product> product = cq.from(Product.class);
            Join<Product, UserAccount> owner = product.join("ownerId");
            cq.select(product).where(cb.equal(owner.get("email"), bob.getEmail()));

            List<Product> results = session.createQuery(cq).getResultList();
            tx2.commit();

            assertTrue(results.size() >= 2);
        }
    }

    // 5) Merge a detached entity
    @Test
    void merge_detachedEntity() {
        UserAccount detached;
        try (Session s1 = sf.openSession()) {
            Transaction tx = s1.beginTransaction();
            detached = createUser(s1, "merge-" + System.nanoTime());
            tx.commit();
        }

        // detached: modify outside any session
        detached.setUsername(detached.getUsername() + "-changed");

        try (Session s2 = sf.openSession()) {
            Transaction tx = s2.beginTransaction();
            UserAccount managed = s2.merge(detached);
            tx.commit();
            assertEquals(detached.getUsername(), managed.getUsername());
        }
    }

    // 6) Delete
    @Test
    void delete_product() {
        Long id;
        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            UserAccount u = createUser(s, "del-" + System.nanoTime());
            Product p = new Product("ToDelete", new BigDecimal("10.00"), u);
            s.persist(p);
            tx.commit();
            id = p.getId();
        }

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            Product p = s.find(Product.class, id);
            assertNotNull(p);
            s.remove(p);
            tx.commit();
        }

        try (Session s = sf.openSession()) {
            Transaction tx = s.beginTransaction();
            Product gone = s.find(Product.class, id);
            tx.commit();
            assertNull(gone);
        }
    }

    // helper
    private UserAccount createUser(Session s, String base) {
        UserAccount u = new UserAccount(base, base + "@example.com");
        s.persist(u);
        return u;
    }
}
