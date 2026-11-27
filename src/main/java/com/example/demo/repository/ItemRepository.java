package com.example.demo.repository;

import com.example.demo.model.Item;
import com.example.demo.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {

    // Find items by their type (Lost/Found) and their current status (Active/Claimed)
    List<Item> findByItemTypeAndStatus(String itemType, String status);

    // Find all items by type (Lost or Found)
    List<Item> findByItemType(String itemType);

    // Find all items by status (Active or Claimed)
    List<Item> findByStatus(String status);

    // Find all items posted by a specific User
    List<Item> findByUser(User user);

    // Find all items posted by a specific User ID
    List<Item> findByUser_UserId(Long userId);

    // Find all items in a specific category (e.g., Electronics, Books, ID Cards)
    List<Item> findByCategory(String category);

    // Search items whose title contains the given keyword (case-insensitive)
    List<Item> findByTitleContainingIgnoreCase(String keyword);
}
