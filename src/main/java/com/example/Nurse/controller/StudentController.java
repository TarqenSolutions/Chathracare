package com.example.Nurse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.Nurse.dto.StudentExistsRequest;
import com.example.Nurse.dto.StudentExistsResponse;
import com.example.Nurse.dto.StudentRegisterRequest;
import com.example.Nurse.dto.StudentSearchRequest;
import com.example.Nurse.entity.Student;
import com.example.Nurse.service.StudentService;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/students")
public class StudentController {
    private final StudentService studentService;

    @PostMapping("/register")
    public ResponseEntity<Student> register(@Valid @RequestBody StudentRegisterRequest studentRegisterRequest,
            HttpServletRequest request) {
        Student student = studentService.register(studentRegisterRequest, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(student);
    }

    @PostMapping("/search")
    public ResponseEntity<Page<Student>> searchStudents(@RequestBody StudentSearchRequest request,
            HttpServletRequest httpRequest) {
        return ResponseEntity.ok(studentService.searchStudents(request, httpRequest));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Student> getStudent(@PathVariable Long id, HttpServletRequest request) {
        Student student = studentService.getStudentById(id, request);
        return ResponseEntity.ok(student);
    }

    @GetMapping("/school/{schoolId}")
    public ResponseEntity<List<Student>> getStudentsBySchool(@PathVariable Long schoolId, HttpServletRequest request) {
        // ... existing method body ...
        try {
            List<Student> students = studentService.getStudentsBySchool(schoolId, request);
            return ResponseEntity.ok(students);
        } catch (Exception e) {
            throw e;
        }
    }

    @PostMapping("/check-exists")
    public ResponseEntity<StudentExistsResponse> checkExists(@RequestBody StudentExistsRequest request) {
        return ResponseEntity.ok(studentService.checkExists(request));
    }

    @PutMapping("/{id}/deactivate")
    public ResponseEntity<Void> deactivate(@PathVariable Long id, HttpServletRequest request) {
        studentService.deactivateStudent(id, request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/transfer")
    public ResponseEntity<?> adminTransfer(@RequestBody com.example.Nurse.dto.StudentTransferRequest transferReq,
            HttpServletRequest request) {
        try {
            Long studentId = Long.parseLong(transferReq.getPhone()); // In frontend we pass student id as 'phone'
                                                                     // property to reuse format
            studentService.adminTransferStudent(studentId, transferReq.getNewSchoolId(), request);
            return ResponseEntity.ok().build();
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest().body("Invalid student ID in transfer request.");
        }
    }
}
