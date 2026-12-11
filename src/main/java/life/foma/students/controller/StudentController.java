package life.foma.students.controller;
import jakarta.validation.Valid;
import life.foma.students.model.Student;
import life.foma.students.service.StudentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
@Controller
public class StudentController {
  private final StudentService service;
  public StudentController(StudentService service){this.service=service;}
  @GetMapping("/") public String list(@RequestParam(required=false) String search,Model model){
    model.addAttribute("students",service.findAll(search));model.addAttribute("totalStudents",service.count());
    model.addAttribute("search",search==null?"":search);return "students/list";
  }
  @GetMapping("/students/new") public String create(Model model){
    model.addAttribute("student",new Student());model.addAttribute("pageTitle","Add student");return "students/form";
  }
  @GetMapping("/students/{id}/edit") public String edit(@PathVariable Long id,Model model){
    model.addAttribute("student",service.findById(id));model.addAttribute("pageTitle","Edit student");return "students/form";
  }
  @PostMapping("/students") public String save(@Valid @ModelAttribute("student") Student student,BindingResult result,Model model,RedirectAttributes flash){
    if(result.hasErrors()){model.addAttribute("pageTitle",student.getId()==null?"Add student":"Edit student");return "students/form";}
    try{service.save(student);flash.addFlashAttribute("successMessage","Student saved successfully.");return "redirect:/";}
    catch(IllegalArgumentException e){result.rejectValue("email","duplicate",e.getMessage());model.addAttribute("pageTitle",student.getId()==null?"Add student":"Edit student");return "students/form";}
  }
  @PostMapping("/students/{id}/delete") public String delete(@PathVariable Long id,RedirectAttributes flash){
    service.delete(id);flash.addFlashAttribute("successMessage","Student deleted.");return "redirect:/";
  }
}
