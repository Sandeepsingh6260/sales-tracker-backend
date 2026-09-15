package com.dollop.app.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "targets")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Target {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id", nullable = false)
    private Company company;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    private Integer targetMonth;   // 1-12
    private Integer targetYear;
    private Double targetAmount;

    @Column(updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}