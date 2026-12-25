package fr.stageflow.lite.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "app_users", uniqueConstraints = @UniqueConstraint(columnNames = "username"))
public class AppUser {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, unique = true)
    private String username;
    @Column(nullable = false)
    private String password;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Role role;
    private String department;
    private String company;

    protected AppUser() {}

    public AppUser(String username, String password, Role role, String department, String company) {
        this.username = username;
        this.password = password;
        this.role = role;
        this.department = department;
        this.company = company;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public Role getRole() { return role; }
    public String getDepartment() { return department; }
    public String getCompany() { return company; }
}
