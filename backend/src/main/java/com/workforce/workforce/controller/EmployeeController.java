package com.workforce.workforce.controller;

import com.workforce.workforce.entity.Employee;
import com.workforce.workforce.entity.Role;
import com.workforce.workforce.repository.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {

    private final EmployeeRepository repo;
    private final UserRepository userRepo;
    private final TaskRepository taskRepo;
    private final ShiftAssignmentRepository shiftAssignmentRepo;
    private final AttendanceRepository attendanceRepo;
    private final LeaveRequestRepository leaveRepo;
    private final PayrollRepository payrollRepo;
    private final FaceDataRepository faceRepo;
    private final EmployeeMetricsRepository metricsRepo;
    private final AttritionPredictionRepository predictionRepo;

    public EmployeeController(EmployeeRepository repo, UserRepository userRepo, TaskRepository taskRepo,
                              ShiftAssignmentRepository shiftAssignmentRepo, AttendanceRepository attendanceRepo,
                              LeaveRequestRepository leaveRepo, PayrollRepository payrollRepo,
                              FaceDataRepository faceRepo, EmployeeMetricsRepository metricsRepo,
                              AttritionPredictionRepository predictionRepo) {
        this.repo = repo;
        this.userRepo = userRepo;
        this.taskRepo = taskRepo;
        this.shiftAssignmentRepo = shiftAssignmentRepo;
        this.attendanceRepo = attendanceRepo;
        this.leaveRepo = leaveRepo;
        this.payrollRepo = payrollRepo;
        this.faceRepo = faceRepo;
        this.metricsRepo = metricsRepo;
        this.predictionRepo = predictionRepo;
    }

    @GetMapping
    public List<Employee> getAll() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Employee> getOne(@PathVariable Long id) {
        return repo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public Employee create(@Valid @RequestBody Employee e) {
        e.setId(null);
        return repo.save(e);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Employee> update(@PathVariable Long id, @Valid @RequestBody Employee e) {
        return repo.findById(id).map(existing -> {
            existing.setEmployeeCode(e.getEmployeeCode());
            existing.setFirstName(e.getFirstName());
            existing.setLastName(e.getLastName());
            existing.setEmail(e.getEmail());
            existing.setPhone(e.getPhone());
            existing.setJobTitle(e.getJobTitle());
            existing.setDepartment(e.getDepartment());
            existing.setBaseSalary(e.getBaseSalary());
            existing.setHireDate(e.getHireDate());
            existing.setStatus(e.getStatus());
            return ResponseEntity.ok(repo.save(existing));
        }).orElse(ResponseEntity.notFound().build());
    }

    /**
     * Deletes an employee together with everything that points at them. Other tables hold
     * foreign keys to employees, so deleting only the employee row fails in PostgreSQL.
     * It all runs in one transaction: either everything is removed or nothing is.
     */
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<?> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        boolean linkedToAdmin = userRepo.findByEmployeeId(id).stream()
                .anyMatch(u -> u.getRole() == Role.ADMIN);
        if (linkedToAdmin) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "message", "This employee is linked to an admin login account, so it cannot be deleted."));
        }

        taskRepo.deleteByAssignedToId(id);
        shiftAssignmentRepo.deleteByEmployeeId(id);
        attendanceRepo.deleteByEmployeeId(id);
        leaveRepo.deleteByEmployeeId(id);
        payrollRepo.deleteByEmployeeId(id);
        faceRepo.deleteByEmployeeId(id);
        metricsRepo.deleteByEmployeeId(id);
        predictionRepo.deleteByEmployeeId(id);
        userRepo.deleteByEmployeeId(id);

        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
