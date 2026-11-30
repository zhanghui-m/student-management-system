package com.example.studentmanagement.service.impl;

import com.example.studentmanagement.dto.StudentRequestDTO;
import com.example.studentmanagement.dto.StudentResponseDTO;
import com.example.studentmanagement.dto.StudentUpdateDTO;
import com.example.studentmanagement.entity.Student;
import com.example.studentmanagement.exception.DuplicateResourceException;
import com.example.studentmanagement.exception.InvalidInputException;
import com.example.studentmanagement.exception.ResourceNotFoundException;
import com.example.studentmanagement.repository.StudentRepository;
import com.example.studentmanagement.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;

    @Override
    @Transactional
    public StudentResponseDTO createStudent(StudentRequestDTO requestDTO) {
        if (studentRepository.existsByEmail(requestDTO.getEmail())) {
            throw new DuplicateResourceException("Student with email " + requestDTO.getEmail() + " already exists");
        }
        Student student = Student.builder()
                .name(requestDTO.getName())
                .age(requestDTO.getAge())
                .gender(requestDTO.getGender())
                .email(requestDTO.getEmail())
                .build();
        return mapToResponseDTO(studentRepository.save(student));
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentResponseDTO> getAllStudents() {
        return studentRepository.findAll().stream().map(this::mapToResponseDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponseDTO getStudentById(Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        return mapToResponseDTO(student);
    }

    @Override
    @Transactional
    public StudentResponseDTO updateStudent(Long id, StudentUpdateDTO updateDTO) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with id: " + id));
        if (updateDTO.getEmail() != null && !updateDTO.getEmail().equals(student.getEmail())) {
            if (studentRepository.existsByEmailAndIdNot(updateDTO.getEmail(), id)) {
                throw new DuplicateResourceException("Student with email " + updateDTO.getEmail() + " already exists");
            }
            student.setEmail(updateDTO.getEmail());
        }
        if (updateDTO.getName() != null) student.setName(updateDTO.getName());
        if (updateDTO.getAge() != null) student.setAge(updateDTO.getAge());
        if (updateDTO.getGender() != null) student.setGender(updateDTO.getGender());
        return mapToResponseDTO(studentRepository.save(student));
    }

    @Override
    @Transactional
    public void deleteStudent(Long id) {
        if (!studentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Student not found with id: " + id);
        }
        studentRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponseDTO getStudentByEmail(String email) {
        Student student = studentRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with email: " + email));
        return mapToResponseDTO(student);
    }

    @Override
    @Transactional
    public List<StudentResponseDTO> importStudentsFromCsv(String csvContent) {
        if (csvContent == null || csvContent.isBlank()) {
            throw new InvalidInputException("CSV content must not be empty");
        }
        String[] lines = csvContent.replace("\uFEFF", "").split("\\R");
        if (lines.length < 2 || !lines[0].trim().equalsIgnoreCase("name,age,gender,email")) {
            throw new InvalidInputException("CSV header must be: name,age,gender,email");
        }

        List<Student> students = new ArrayList<>();
        Set<String> emailsInFile = new HashSet<>();
        for (int i = 1; i < lines.length; i++) {
            if (lines[i].isBlank()) continue;
            List<String> fields = parseCsvLine(lines[i]);
            if (fields.size() != 4) {
                throw new InvalidInputException("Invalid CSV row " + (i + 1) + ": expected 4 columns");
            }

            String name = fields.get(0).trim();
            String ageText = fields.get(1).trim();
            String gender = fields.get(2).trim().toUpperCase();
            String email = fields.get(3).trim().toLowerCase();

            if (name.length() < 2 || name.length() > 100) {
                throw new InvalidInputException("Invalid name at CSV row " + (i + 1));
            }
            int age;
            try {
                age = Integer.parseInt(ageText);
            } catch (NumberFormatException ex) {
                throw new InvalidInputException("Invalid age at CSV row " + (i + 1));
            }
            if (age < 1 || age > 150) {
                throw new InvalidInputException("Age must be between 1 and 150 at CSV row " + (i + 1));
            }
            if (!gender.equals("MALE") && !gender.equals("FEMALE") && !gender.equals("OTHER")) {
                throw new InvalidInputException("Invalid gender at CSV row " + (i + 1));
            }
            if (!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                throw new InvalidInputException("Invalid email at CSV row " + (i + 1));
            }
            if (!emailsInFile.add(email) || studentRepository.existsByEmail(email)) {
                throw new DuplicateResourceException("Duplicate email at CSV row " + (i + 1) + ": " + email);
            }

            students.add(Student.builder()
                    .name(name).age(age).gender(gender).email(email).build());
        }
        if (students.isEmpty()) {
            throw new InvalidInputException("CSV contains no student records");
        }
        return studentRepository.saveAll(students).stream()
                .map(this::mapToResponseDTO).collect(Collectors.toList());
    }

    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder value = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    value.append('"');
                    i++;
                } else {
                    quoted = !quoted;
                }
            } else if (ch == ',' && !quoted) {
                values.add(value.toString());
                value.setLength(0);
            } else {
                value.append(ch);
            }
        }
        if (quoted) {
            throw new InvalidInputException("Malformed CSV: unclosed quoted field");
        }
        values.add(value.toString());
        return values;
    }

    private StudentResponseDTO mapToResponseDTO(Student student) {
        return StudentResponseDTO.builder()
                .id(student.getId())
                .name(student.getName())
                .age(student.getAge())
                .gender(student.getGender())
                .email(student.getEmail())
                .createdAt(student.getCreatedAt())
                .updatedAt(student.getUpdatedAt())
                .build();
    }
}
