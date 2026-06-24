package dev.chatservice.repository.repositoryimpl;

import dev.chatservice.dto.GroupSettingConversationDTO;
import dev.chatservice.entity.Conversation;
import dev.chatservice.entity.GroupMember;
import dev.chatservice.repository.ConversationRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Repository
@Transactional
public class ConversationRepositoryImpl implements ConversationRepository {
    @PersistenceContext
    private EntityManager em;

    @Override
    public Conversation save(Conversation conversation) {
        if (conversation.getId() != null) {
             em.merge(conversation);
        } else {
            em.persist(conversation);
        }
        return conversation;
    }

    @Override
    public Conversation findById(UUID id) {
        return  em.find(Conversation.class, id);
    }

    @Override
    public void delete(Conversation conversation) {
     em.remove(conversation);
    }

    @Override
    public List<Conversation> findAllGroupByUserId(UUID userId) {
        String hql = "select c from Conversation c join Group g on c.id = g.conversationId join GroupMember gm on g.id = gm.groupId where gm.userId = :userId";
        return em.createQuery(hql, Conversation.class)
                .setParameter("userId", userId)
                .getResultList();
    }

    @Override
    public List<Conversation> findAllConversationOneToOne(UUID userId) {
        String hql = "select c from Conversation c join DirectConversation dc on c.id = dc.conversationId where dc.user1Id = :userId or dc.user2Id = :userId";
        return em.createQuery(hql, Conversation.class)
                .setParameter("userId", userId)
                .getResultList();
    }

}
