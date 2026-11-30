package com.dineflow.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_conversation")
@Getter @Setter @NoArgsConstructor
public class AIConversation {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne @JoinColumn(name = "user_id")
    private User user;
    @Column(length = 2000)
    private String userMessage;
    @Column(length = 4000)
    private String reply;
    private String mode;
    private LocalDateTime createdAt = LocalDateTime.now();
}
