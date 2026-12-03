package Entity;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;


import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.ToString;

@Entity
@Table(name = "Bill")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Bill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "BillId")
    private Integer billId;

    @ManyToOne
    @JoinColumn(name = "UserId")
    @ToString.Exclude
    private Users user;
    
    @OneToMany(mappedBy = "bill", cascade = CascadeType.ALL)
    @ToString.Exclude
    private List<BillDetail> billDetails;

    @Column(name = "TableNumber", nullable = false)
    private String tableNumber;

    @Column(name = "Total",precision = 12,scale = 2)
    private BigDecimal total;

    @Column(name = "Status")
    private String status;

    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "CreatedDate")
    private Date createdDate;

    @Column(name = "Note")
    private String note;
}