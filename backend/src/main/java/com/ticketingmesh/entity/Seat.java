package com.ticketingmesh.entity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.io.Serializable;
@Entity @Table(name="seats") @Data @NoArgsConstructor @AllArgsConstructor
public class Seat implements Serializable {
    private static final long serialVersionUID = 1L;
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private String seatNumber;
    @Enumerated(EnumType.STRING) @Column(nullable=false, columnDefinition="varchar(20) default 'AVAILABLE'")
    private SeatStatus status = SeatStatus.AVAILABLE;
    @Version private Integer version;
}
