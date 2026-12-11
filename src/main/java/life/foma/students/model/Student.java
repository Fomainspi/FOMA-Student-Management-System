package life.foma.students.model;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
@Entity @Table(name="students")
public class Student {
  @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
  @NotBlank(message="Full name is required.") @Size(max=100)
  @Column(nullable=false,length=100) private String fullName;
  @NotBlank(message="Email is required.") @Email(message="Enter a valid email.")
  @Size(max=150) @Column(nullable=false,unique=true,length=150) private String email;
  @NotBlank(message="Course is required.") @Size(max=100)
  @Column(nullable=false,length=100) private String course;
  public Student() {}
  public Long getId(){return id;} public void setId(Long id){this.id=id;}
  public String getFullName(){return fullName;} public void setFullName(String v){fullName=v;}
  public String getEmail(){return email;} public void setEmail(String v){email=v;}
  public String getCourse(){return course;} public void setCourse(String v){course=v;}
}
