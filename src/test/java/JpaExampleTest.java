import com.endava.hibernate.Product;
import com.endava.hibernate.UserAccount;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class JpaExampleTest {

    private static EntityManagerFactory emf;

    @BeforeAll
    static void init() {
        emf = Persistence.createEntityManagerFactory("myJpaUnit");
    }

    @AfterAll
    static void tearDown() {
        if (emf != null) emf.close();
    }

    // 1) Basic persist and commit (JPA)
    @Test
    void jpa_basicPersistAndCommit() {
        EntityManager em = emf.createEntityManager();
        em.getTransaction().begin();

        UserAccount user = new UserAccount("jpa-daniel", "jpa-daniel@example.com");
        em.persist(user);

        Product p1 = new Product("Laptop", new BigDecimal("999.99"), user);
        em.persist(p1);

        em.getTransaction().commit();
        em.close();

        assertNotNull(user.getId());
        assertNotNull(p1.getId());
    }

    // 2) JPQL query
    @Test
    void jpa_jpqlQueryFindUserByEmail() {
        EntityManager em = emf.createEntityManager();

        em.getTransaction().begin();
        UserAccount user = new UserAccount("jpa-alice", "jpa-alice@example.com");
        em.persist(user);
        em.getTransaction().commit();

        // query using JPQL
        TypedQuery<UserAccount> query = em.createQuery(
                "SELECT u FROM UserAccount u WHERE u.email = :email", UserAccount.class);
        query.setParameter("email", user.getEmail());

        UserAccount found = query.getSingleResult();
        em.close();

        assertNotNull(found);
        assertEquals(user.getUsername(), found.getUsername());
    }

    // 3) Criteria API
    @Test
    void jpa_criteriaQueryProductsByOwner() {
        EntityManager em = emf.createEntityManager();
        em.getTransaction().begin();

        UserAccount bob = new UserAccount("jpa-bob", "jpa-bob@example.com");
        em.persist(bob);
        em.persist(new Product("Keyboard", new BigDecimal("49.99"), bob));
        em.persist(new Product("Mouse", new BigDecimal("19.99"), bob));
        em.getTransaction().commit();

        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Product> cq = cb.createQuery(Product.class);
        Root<Product> root = cq.from(Product.class);
        cq.select(root).where(cb.equal(root.get("owner"), bob));

        List<Product> results = em.createQuery(cq).getResultList();
        em.close();

        assertTrue(results.size() >= 2);
    }
}
