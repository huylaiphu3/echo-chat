package dev.chatservice.event;

import dev.chatservice.dto.MemberDTO;
import dev.chatservice.dto.UserOneToOneDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MessageReadEvent {
    private List<MemberDTO> members;
    private UserOneToOneDTO userOneToOneDTO;
    private String conversationType;
    private UUID conversationId;
}
