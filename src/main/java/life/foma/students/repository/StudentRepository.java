package life.foma.students.repository;
import life.foma.students.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface StudentRepository extends JpaRepository<Student,Long> {
  boolean existsByEmailIgnoreCase(String email);
  boolean existsByEmailIgnoreCaseAndIdNot(String email,Long id);
  List<Student> findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(String name,String email);
}
