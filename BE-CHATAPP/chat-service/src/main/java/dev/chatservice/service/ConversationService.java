package dev.chatservice.service;
import dev.chatservice.dto.*;
import dev.chatservice.entity.Conversation;
import dev.chatservice.entity.GroupMember;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.UUID;

public interface ConversationService {
    UUID createDirectConversation(UUID creatorId,CreateDirectConversationRequest request);
    UUID createConversationGroup(UUID creatorId, CreateConversationGroupDTO request);
    Conversation changeNameGroup(UUID creatorId, ChangeNameGroupChat request);
    List<GroupMember> addMemberToConversation(UUID creatorId, AddMemberToGroup request);
    Conversation changeAvatarGroup(UUID creatorId, ChangeAvatarGroupChat request);
    List<GroupMember> removeMemberGroup (UUID creatorId, RemoveMemberGroupDTO request);
    List<Conversation> getAllGroupByUserId(UUID creatorId);
    List<GroupSettingConversationDTO> findAllGroupSettingByUserId(UUID userId, String authHeader, RestTemplate restTemplate, String url);
    List<MemberDTO> findAllMemberByConversationId(UUID conversationId, String authHeader, RestTemplate restTemplate, String url);
    UserOneToOneDTO findOneToOneUser (UUID conversationId, UUID userId, String authHeader, RestTemplate restTemplate, String url);
    Conversation findConversationById(UUID conversationId);
    List<Conversation> findAllConversationOneToOne(UUID userId);
}
