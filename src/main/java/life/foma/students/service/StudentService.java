package life.foma.students.service;
import life.foma.students.model.Student;
import life.foma.students.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
@Service @Transactional
public class StudentService {
  private final StudentRepository repo;
  public StudentService(StudentRepository repo){this.repo=repo;}
  @Transactional(readOnly=true) public List<Student> findAll(String q){
    return q==null||q.isBlank()?repo.findAll():repo.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(q.trim(),q.trim());
  }
  @Transactional(readOnly=true) public long count(){return repo.count();}
  @Transactional(readOnly=true) public Student findById(Long id){
    return repo.findById(id).orElseThrow(()->new IllegalArgumentException("Student not found."));
  }
  public Student save(Student s){
    boolean duplicate=s.getId()==null?repo.existsByEmailIgnoreCase(s.getEmail()):repo.existsByEmailIgnoreCaseAndIdNot(s.getEmail(),s.getId());
    if(duplicate) throw new IllegalArgumentException("A student with this email already exists.");
    return repo.save(s);
  }
  public void delete(Long id){if(!repo.existsById(id))throw new IllegalArgumentException("Student not found.");repo.deleteById(id);}
}
