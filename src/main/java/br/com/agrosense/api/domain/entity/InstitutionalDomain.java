package br.com.agrosense.api.domain.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "institutional_domains")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InstitutionalDomain {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String domain;
}
