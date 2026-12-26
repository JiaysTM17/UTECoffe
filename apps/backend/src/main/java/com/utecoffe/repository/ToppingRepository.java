package com.utecoffe.repository;

import com.utecoffe.entity.Topping;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ToppingRepository extends JpaRepository<Topping, Long> {
    List<Topping> findByIsAvailableTrue();
    java.util.Optional<Topping> findFirstByNameIgnoreCase(String name);
}
