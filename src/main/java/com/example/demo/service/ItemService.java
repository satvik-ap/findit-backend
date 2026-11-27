package com.example.demo.service;

import com.example.demo.model.Item;
import com.example.demo.model.User;
import com.example.demo.repository.ItemRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class ItemService {

    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    public ItemService(ItemRepository itemRepository, UserRepository userRepository) {
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    // Report a new item (Lost or Found) linked to the user who reports it
    public Item createItem(Item item, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        item.setUser(user);

        // Default date to today if not provided
        if (item.getDate() == null) {
            item.setDate(LocalDate.now());
        }

        // Default status to "Active" if not provided
        if (item.getStatus() == null || item.getStatus().trim().isEmpty()) {
            item.setStatus("Active");
        }

        return itemRepository.save(item);
    }

    // Retrieve all reported items
    public List<Item> getAllItems() {
        return itemRepository.findAll();
    }

    // Retrieve a single item by its ID
    public Optional<Item> getItemById(Long itemId) {
        return itemRepository.findById(itemId);
    }

    // Retrieve items filtered by type (Lost / Found) and status (Active / Claimed)
    public List<Item> getItemsByTypeAndStatus(String itemType, String status) {
        return itemRepository.findByItemTypeAndStatus(itemType, status);
    }

    // Retrieve items filtered by type (Lost or Found)
    public List<Item> getItemsByType(String itemType) {
        return itemRepository.findByItemType(itemType);
    }

    // Retrieve items filtered by status (Active or Claimed)
    public List<Item> getItemsByStatus(String status) {
        return itemRepository.findByStatus(status);
    }

    // Retrieve all items reported by a specific user
    public List<Item> getItemsByUserId(Long userId) {
        return itemRepository.findByUser_UserId(userId);
    }

    // Retrieve items by category (e.g., Electronics, Documents, Keys)
    public List<Item> getItemsByCategory(String category) {
        return itemRepository.findByCategory(category);
    }

    // Search items by keyword in their title
    public List<Item> searchItemsByTitle(String keyword) {
        return itemRepository.findByTitleContainingIgnoreCase(keyword);
    }

    // Update an existing item's details
    public Item updateItem(Long itemId, Item updatedDetails) {
        return itemRepository.findById(itemId).map(item -> {
            if (updatedDetails.getTitle() != null) item.setTitle(updatedDetails.getTitle());
            if (updatedDetails.getDescription() != null) item.setDescription(updatedDetails.getDescription());
            if (updatedDetails.getCategory() != null) item.setCategory(updatedDetails.getCategory());
            if (updatedDetails.getItemType() != null) item.setItemType(updatedDetails.getItemType());
            if (updatedDetails.getImage() != null) item.setImage(updatedDetails.getImage());
            if (updatedDetails.getDate() != null) item.setDate(updatedDetails.getDate());
            if (updatedDetails.getStatus() != null) item.setStatus(updatedDetails.getStatus());
            return itemRepository.save(item);
        }).orElseThrow(() -> new RuntimeException("Item not found with id: " + itemId));
    }

    // Update the item status specifically (e.g., marking as "Claimed")
    public Item updateItemStatus(Long itemId, String newStatus) {
        return itemRepository.findById(itemId).map(item -> {
            item.setStatus(newStatus);
            return itemRepository.save(item);
        }).orElseThrow(() -> new RuntimeException("Item not found with id: " + itemId));
    }

    // Delete an item report
    public void deleteItem(Long itemId) {
        if (!itemRepository.existsById(itemId)) {
            throw new RuntimeException("Item not found with id: " + itemId);
        }
        itemRepository.deleteById(itemId);
    }
}
