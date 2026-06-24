package dev.chatservice.repository.repositoryimpl;

import dev.chatservice.entity.GroupMember;
import dev.chatservice.repository.GroupMemberRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Repository
@Transactional
public class GroupMemberRepositoryImpl implements GroupMemberRepository {

    @PersistenceContext
    private EntityManager em;
    @Override
    public List<GroupMember> getList() {
        String sql = "SELECT gm FROM GroupMember gm";
        return em.createQuery(sql, GroupMember.class).getResultList();
    }

    @Override
    public List<GroupMember> getByGroupId(UUID groupId) {
        String sql = "SELECT gm FROM GroupMember gm WHERE gm.groupId = :groupId";
        return em.createQuery(sql, GroupMember.class)
                .setParameter("groupId", groupId)
                .getResultList();
    }

    @Override
    public List<GroupMember> getAllByUserId(UUID userId) {
        String sql = "SELECT gm FROM GroupMember gm WHERE gm.userId = :userId";
        return em.createQuery(sql, GroupMember.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    @Override
    public GroupMember getById(UUID id) {
        return em.find(GroupMember.class, id);
    }

    @Override
    public GroupMember save(GroupMember groupMember) {
        if (groupMember.getId() == null) {
            em.persist(groupMember);
            return groupMember;
        } else {
            return em.merge(groupMember);
        }
    }

    @Override
    public int deleteById(UUID id) {
        return em.createQuery("DELETE FROM GroupMember gm WHERE gm.id = :id")
                .setParameter("id", id)
                .executeUpdate();
    }

    @Override
    public GroupMember getByUserId(UUID userId) {
        String sql = "SELECT gm FROM GroupMember gm WHERE gm.userId = :userId";
        return em.createQuery(sql, GroupMember.class).setParameter("userId", userId).getSingleResult();
    }

    @Override
    public GroupMember getByGroupIdAndUserId(UUID groupId, UUID userId) {
        String hql = "SELECT gm FROM GroupMember gm WHERE gm.groupId = :groupId AND gm.userId = :userId";
        return em.createQuery(hql, GroupMember.class)
                .getSingleResult();
    }
}
