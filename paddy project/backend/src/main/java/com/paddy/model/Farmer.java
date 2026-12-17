package com.paddy.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity @Table(name = "farmers")
public class Farmer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
    public String mobile;
    @Column(name = "full_name") public String fullName;
    public String state;
    public String district;
    public String village;
    public String address;
    @Column(name = "farmer_gov_id") public String farmerGovId;
    @Column(name = "bank_holder_name") public String bankHolderName;
    @Column(name = "bank_account_no") public String bankAccountNo;
    public String ifsc;
    @Column(name = "document_path") public String documentPath;
    @Column(name = "created_at") public LocalDateTime createdAt;
    @Column(name = "updated_at") public LocalDateTime updatedAt;

    public boolean isComplete() {
        return fullName != null && state != null && district != null && village != null && address != null
            && farmerGovId != null && bankHolderName != null && bankAccountNo != null && ifsc != null;
    }
}
