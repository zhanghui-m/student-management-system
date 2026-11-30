package com.example.studentmanagement.service;
import com.example.studentmanagement.exception.DuplicateResourceException;
import com.example.studentmanagement.exception.InvalidInputException;
import com.example.studentmanagement.repository.StudentRepository;
import com.example.studentmanagement.service.impl.StudentServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;
@ExtendWith(MockitoExtension.class)
class CsvStudentImportTest {
 @Mock StudentRepository repository;
 @InjectMocks StudentServiceImpl service;
 @Test void importsValidRows() {
  when(repository.existsByEmail(anyString())).thenReturn(false);
  when(repository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
  var result=service.importStudentsFromCsv("name,age,gender,email\nAlice,21,FEMALE,alice@example.com\nBob,20,MALE,bob@example.com");
  assertEquals(2,result.size()); verify(repository).saveAll(anyList());
 }
 @Test void rejectsWrongHeader() {
  assertThrows(InvalidInputException.class,()->service.importStudentsFromCsv("student,age,gender,email\nAlice,21,FEMALE,a@example.com"));
  verify(repository,never()).saveAll(anyList());
 }
 @Test void rejectsInvalidAge() {
  assertThrows(InvalidInputException.class,()->service.importStudentsFromCsv("name,age,gender,email\nAlice,no,FEMALE,a@example.com"));
  verify(repository,never()).saveAll(anyList());
 }
 @Test void rejectsDuplicateEmailWithinFile() {
  assertThrows(DuplicateResourceException.class,()->service.importStudentsFromCsv("name,age,gender,email\nAlice,21,FEMALE,a@example.com\nBob,20,MALE,a@example.com"));
  verify(repository,never()).saveAll(anyList());
 }
 @Test void rejectsMalformedQuotedField() {
  assertThrows(InvalidInputException.class,()->service.importStudentsFromCsv("name,age,gender,email\n\"Alice,21,FEMALE,a@example.com"));
 }
}