package dev.chatservice.repository.repositoryimpl;

import dev.chatservice.entity.Group;
import dev.chatservice.repository.GroupRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Repository
@Transactional
public class GroupRepositoryImpl implements GroupRepository {

    @PersistenceContext
    private EntityManager em;

    @Override
    public List<Group> getList() {
        return em.createQuery("SELECT g FROM Group g", Group.class).getResultList();
    }

    @Override
    public Group getById(UUID id) {
        return em.find(Group.class, id);
    }

    @Override
    public Group save(Group group) {
        if (group.getId() != null) {
            em.merge(group);
        } else {
            em.persist(group);
        }
        return group;
    }

    @Override
    public int deleteById(UUID id) {
        return em.createQuery("DELETE FROM Group g WHERE g.id = :id")
                .setParameter("id", id)
                .executeUpdate();

    }

    @Override
    public Group getByConversationId(UUID conversationId) {
        return em.createQuery("SELECT g FROM Group g WHERE g.conversationId = :conversationId", Group.class)
                .setParameter("conversationId", conversationId)
                .getSingleResult();
    }
}
