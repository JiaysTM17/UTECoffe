package com.utecoffe.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "user_addresses", indexes = {
    @Index(name = "idx_user_addresses_user_default", columnList = "user_id, isDefault")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserAddress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 150)
    private String recipientName;

    @Column(nullable = false, length = 20)
    private String recipientPhone;

    @Column(nullable = false, length = 255)
    private String addressLine;

    @Column(length = 100)
    private String ward;

    @Column(length = 100)
    private String district;

    @Column(length = 100)
    private String city;

    private Double latitude;
    private Double longitude;

    @Builder.Default
    private Boolean isDefault = false;
}
