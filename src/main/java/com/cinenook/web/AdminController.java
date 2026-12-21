package com.cinenook.web;
import com.cinenook.service.AdminService;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import java.util.*;
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService admin;
    public AdminController(AdminService admin){this.admin=admin;}
    @GetMapping("/movies") public List<Dto.MovieView> movies(){return admin.allMovies();}
    @PostMapping("/movies") @ResponseStatus(HttpStatus.CREATED) public Dto.MovieView create(@Valid @RequestBody Dto.MovieInput in){return admin.add(in);}
    @PutMapping("/movies/{id}") public Dto.MovieView update(@PathVariable Long id,@Valid @RequestBody Dto.MovieInput in){return admin.edit(id,in);}
    @DeleteMapping("/movies/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void archive(@PathVariable Long id){admin.archive(id);}
    @PostMapping("/shows") @ResponseStatus(HttpStatus.CREATED) public Dto.ShowView schedule(@Valid @RequestBody Dto.ShowInput in){return admin.schedule(in);}
}
