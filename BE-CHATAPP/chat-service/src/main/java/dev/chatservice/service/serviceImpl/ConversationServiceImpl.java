package dev.chatservice.service.serviceImpl;
import dev.chatservice.dto.*;
import dev.chatservice.entity.*;
import dev.chatservice.repository.ConversationRepository;
import dev.chatservice.service.*;
import dev.echochatcommon.api.ApiResponse;
import dev.echochatcommon.exception.AppException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ConversationServiceImpl implements ConversationService {
    @Autowired
    private ConversationRepository conversationRepository;
    @Autowired
    private DirectConversationService directConversationService;
    @Autowired
    private ConversationParticipantService conversationParticipantService;
    @Autowired
    private GroupService groupService;
    @Autowired
    private GroupMemberService groupMemberService;
    @Override
    @Transactional
    public UUID createDirectConversation(UUID creatorId, CreateDirectConversationRequest request) {
        UUID targetUserId = request.targetUserId();
        UUID minUserId = creatorId.compareTo(targetUserId) < 0 ? creatorId : targetUserId;
        UUID maxUserId = creatorId.compareTo(targetUserId) < 0 ? targetUserId : creatorId;
        //TODO: check đã tồn tại chưa-làm sau -> đã làm
        Optional<DirectConversation> directConversation = directConversationService.findByUser1IdAndUser2Id(minUserId, maxUserId);
        if (directConversation.isPresent()) {
            return directConversation.get().getConversationId();
        }
        //nếu chưa tồn tại
        Conversation conversation = new Conversation();
        conversation.setCreatedBy(creatorId);
        conversation.setCreatedAt(LocalDateTime.now());
        conversation.setType("DIRECT");
        conversation.setStatus("ACTIVE");
        conversationRepository.save(conversation);
        // trong direct conversation thì luôn chuẩn hóa cặp key userId theo thứ tự từ nhỏ tới lớn
        directConversationService.createDirectConversation(conversation.getId(), minUserId, maxUserId);
        //add user 1 vào participant ( mỗi 1 direct conversation sẽ sinh ra 2 bản ghi conversation participant)
        conversationParticipantService.addParticipant(conversation.getId(), creatorId);
        conversationParticipantService.addParticipant(conversation.getId(), targetUserId);
        return conversation.getId();
    }

    @Override
    public UUID createConversationGroup(UUID creatorId, CreateConversationGroupDTO request) {
        Conversation conversation = new Conversation();
        conversation.setCreatedBy(creatorId);
        conversation.setCreatedAt(LocalDateTime.now());
        conversation.setUpdatedAt(LocalDateTime.now());
        conversation.setAvatarUrl(request.avatarUrl());
        conversation.setType("GROUP");
        conversation.setStatus("ACTIVE");
        conversation.setTitle(request.name());
        conversationRepository.save(conversation);
        Group group = new Group();
        group.setConversationId(conversation.getId());
        group.setStatus("ACTIVE");
        group.setOwnerId(creatorId);
        group.setCreatedAt(LocalDateTime.now());
        groupService.save(group);
        GroupMember groupMember = new GroupMember();
        groupMember.setGroupId(group.getId());
        groupMember.setUserId(creatorId);
        groupMember.setRole("OWNER");
        groupMember.setJoinedAt(LocalDateTime.now());
        groupMemberService.save(groupMember);
        for (UUID memberId : request.memberIds()) {
            GroupMember groupMemberNormal = new GroupMember();
            groupMemberNormal.setGroupId(group.getId());
            groupMemberNormal.setUserId(memberId);
            groupMemberNormal.setJoinedAt(LocalDateTime.now());
            groupMemberNormal.setRole("MEMBER");
            groupMemberService.save(groupMemberNormal);
        }
        return conversation.getId();
    }

    @Override
    public Conversation changeNameGroup(UUID creatorId, ChangeNameGroupChat request) {
        GroupMember groupMember = groupMemberService.getByUserId(creatorId);
        if (groupMember == null) {
            throw  new AppException(HttpStatus.BAD_REQUEST,"User not in group");
        } else {
            if (groupMember.getRole().equals("MEMBER")) {
                throw new AppException(HttpStatus.FORBIDDEN, "User not access");
            }
        }
        Group group = groupService.getById(request.groupId());
        if (group == null) {
            throw  new AppException(HttpStatus.BAD_REQUEST,"Group not exist");
        }
        group.setUpdatedAt(LocalDateTime.now());
        group.setName(request.newName());
        groupService.save(group);
        Conversation conversation = conversationRepository.findById(group.getConversationId());
        conversation.setTitle(request.newName());
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationRepository.save(conversation);
        return conversation;
    }

    @Override
    public List<GroupMember> addMemberToConversation(UUID creatorId, AddMemberToGroup request) {
        Group group = groupService.getById(request.groupId());
        if (group == null) {
            throw  new AppException(HttpStatus.BAD_REQUEST,"Group not exist");
        }
        List<GroupMember> groupMembers = new ArrayList<>();
        for (UUID memberId : request.memberIds()) {
            GroupMember groupMember = groupMemberService.getByUserId(memberId);
            if (groupMember != null) {
                throw new AppException(HttpStatus.BAD_REQUEST, "Member already exist");
            }
            GroupMember groupMemberToAdd = new GroupMember();
            groupMemberToAdd.setGroupId(group.getId());
            groupMemberToAdd.setUserId(memberId);
            groupMemberToAdd.setRole(request.role());
            groupMemberToAdd.setJoinedAt(LocalDateTime.now());
            groupMemberToAdd.setStatus("ACTIVE");
            groupMemberService.save(groupMemberToAdd);
            groupMembers.add(groupMember);
        }
        return groupMembers;
    }

    @Override
    public Conversation changeAvatarGroup(UUID creatorId, ChangeAvatarGroupChat request) {
        Group group = groupService.getById(request.groupId());
        if (group == null) {
            throw  new AppException(HttpStatus.BAD_REQUEST,"Group not exist");
        }
        group.setUpdatedAt(LocalDateTime.now());
        group.setAvatarUrl(request.avatarUrl());
        groupService.save(group);
        Conversation conversation = conversationRepository.findById(group.getConversationId());
        conversation.setAvatarUrl(request.avatarUrl());
        conversation.setUpdatedAt(LocalDateTime.now());
        conversation.setUpdatedBy(creatorId);
        conversationRepository.save(conversation);
        return conversation;
    }

    @Override
    public List<GroupMember> removeMemberGroup(UUID creatorId, RemoveMemberGroupDTO request) {
        Group group = groupService.getById(request.groupId());
        if (group == null) {
            throw  new AppException(HttpStatus.BAD_REQUEST,"Group not exist");
        }
        GroupMember groupMember = groupMemberService.getByGroupIdAndUserId(request.groupId(), creatorId);
        if (groupMember == null) {
            throw  new AppException(HttpStatus.BAD_REQUEST,"User not in group");
        } else {
            if (groupMember.getRole().equals("MEMBER")) {
                throw new AppException(HttpStatus.FORBIDDEN, "User not access");
            }
        }
        List<GroupMember> groupMembers = new ArrayList<>();
        for (UUID memberId : request.memberIdList()) {
            GroupMember groupMemberToRemove = groupMemberService.getByUserId(memberId);
            if (groupMemberToRemove == null) {
                throw  new AppException(HttpStatus.BAD_REQUEST,"User not in group");
            }
            groupMembers.add(groupMemberToRemove);
            groupMemberService.deleteById(groupMemberToRemove.getGroupId());
        }

        return groupMembers;
    }

    @Override
    public List<Conversation> getAllGroupByUserId(UUID creatorId) {
        return conversationRepository.findAllGroupByUserId(creatorId);
    }

    @Override
    public List<GroupSettingConversationDTO> findAllGroupSettingByUserId(UUID userId, String authHeader, RestTemplate restTemplate, String url) {
        List<GroupMember> groupMembers = groupMemberService.getAllByUserId(userId);
        List<GroupSettingConversationDTO> groupSettingConversationDTOs = new ArrayList<>();
        for (GroupMember groupMember : groupMembers) {
            Group group = groupService.getById(groupMember.getGroupId());
            Conversation conversation = conversationRepository.findById(group.getConversationId());
            List<GroupMember> members = groupMemberService.getByGroupId(group.getId());
            List<MemberDTO> memberDTOs = new ArrayList<>();
            for (GroupMember member : members) {
                HttpHeaders headers = new HttpHeaders();
                headers.set("X-User-Id", userId.toString());
                headers.set(HttpHeaders.AUTHORIZATION, authHeader);
                headers.setContentType(MediaType.APPLICATION_JSON);
                HttpEntity<String> requestEntity = new HttpEntity<>(headers);
                ResponseEntity<ApiResponse<UserInfor>> response =
                        restTemplate.exchange(
                                url + member.getUserId(),
                                HttpMethod.GET,
                                requestEntity,
                                new ParameterizedTypeReference<>() {}
                        );

                MemberDTO memberDTO = new MemberDTO(
                        member.getUserId(),
                        response.getBody().data().name(),
                        response.getBody().data().avatar(),
                        member.getRole()
                );
                memberDTOs.add(memberDTO);
            }
            GroupSettingConversationDTO groupSettingConversationDTO = new GroupSettingConversationDTO(
                    conversation.getId(),
                    memberDTOs
            );
            groupSettingConversationDTOs.add(groupSettingConversationDTO);
        }
        return groupSettingConversationDTOs;
    }

    @Override
    public List<MemberDTO> findAllMemberByConversationId(UUID conversationId, String authHeader, RestTemplate restTemplate, String url) {
        Conversation conversation = conversationRepository.findById(conversationId);
        Group group = groupService.getByConversationId(conversationId);
        List<GroupMember> groupMembers = groupMemberService.getByGroupId(group.getId());
        List<MemberDTO> memberDTOs = new ArrayList<>();
        for (GroupMember member : groupMembers) {
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-User-Id", member.getUserId().toString());
            headers.set(HttpHeaders.AUTHORIZATION, authHeader);
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<String> requestEntity = new HttpEntity<>(headers);
            ResponseEntity<ApiResponse<UserInfor>> response =
                    restTemplate.exchange(
                            url + member.getUserId(),
                            HttpMethod.GET,
                            requestEntity,
                            new ParameterizedTypeReference<>() {}

                    );
            MemberDTO memberDTO = new MemberDTO(
                    member.getUserId(),
                    response.getBody().data().name(),
                    response.getBody().data().avatar(),
                    member.getRole()
            );
            memberDTOs.add(memberDTO);
        }
        return memberDTOs;
    }

    @Override
    public UserOneToOneDTO findOneToOneUser(UUID conversationId, UUID userId, String authHeader, RestTemplate restTemplate, String url) {
        List<DirectConversation> directConversations =  directConversationService.findByConversationId(conversationId);
        DirectConversation directConversation = directConversations.get(0);
        UUID user1Id = directConversation.getUser1Id();
        UUID user2Id = directConversation.getUser2Id();
        UUID userIdToFind = user1Id.equals(userId) ? user2Id : user1Id;
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", userIdToFind.toString());
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> requestEntity = new HttpEntity<>(headers);
        ResponseEntity<ApiResponse<UserInfor>> response =
                restTemplate.exchange(
                        url + userIdToFind,
                        HttpMethod.GET,
                        requestEntity,
                        new ParameterizedTypeReference<>() {}

                );
        return new UserOneToOneDTO(
                userIdToFind,
                response.getBody().data().name(),
                response.getBody().data().avatar()
        );
    }

    @Override
    public Conversation findConversationById(UUID conversationId) {
        return conversationRepository.findById(conversationId);
    }

    @Override
    public List<Conversation> findAllConversationOneToOne(UUID userId) {
        return conversationRepository.findAllConversationOneToOne(userId);
    }


}
