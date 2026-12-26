package com.utecoffe.controller.mvc;

import com.utecoffe.entity.Product;
import com.utecoffe.service.ProductService;
import com.utecoffe.service.RecommendationService;
import com.utecoffe.service.ReviewService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/menu")
public class MenuController {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(MenuController.class);

    @Autowired
    private ProductService productService;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private RecommendationService recommendationService;

    @Autowired(required = false)
    private com.utecoffe.service.AuthService authService;

    @PostMapping("/reviews")
    @ResponseBody
    public org.springframework.http.ResponseEntity<com.utecoffe.dto.response.ApiResponse<com.utecoffe.entity.Review>> submitWebReview(
            @jakarta.validation.Valid @RequestBody com.utecoffe.dto.request.ReviewRequest request,
            @org.springframework.security.core.annotation.AuthenticationPrincipal org.springframework.security.core.userdetails.UserDetails userDetails) {
        if (userDetails == null || authService == null) {
            return org.springframework.http.ResponseEntity.status(401)
                    .body(com.utecoffe.dto.response.ApiResponse.error("Vui lòng đăng nhập tài khoản để gửi đánh giá."));
        }
        var user = authService.getByEmail(userDetails.getUsername());
        if (user == null) {
            return org.springframework.http.ResponseEntity.status(401)
                    .body(com.utecoffe.dto.response.ApiResponse.error("Phiên đăng nhập không hợp lệ."));
        }
        com.utecoffe.entity.Review created = reviewService.addReview(request, user.getId());
        return org.springframework.http.ResponseEntity.ok(
                com.utecoffe.dto.response.ApiResponse.success(created, "Cảm ơn bạn đã chia sẻ cảm nhận hương vị!"));
    }

    @GetMapping
    public String menu(
            @RequestParam(name = "categoryId", required = false) Long categoryId,
            @RequestParam(name = "category", required = false) String categorySlug,
            Model model) {
        var categories = productService.getAllCategories();
        model.addAttribute("categories", categories);
        Long resolvedCatId = categoryId;
        if (resolvedCatId == null && categorySlug != null && !categorySlug.isBlank() && categories != null) {
            String cleanSlug = categorySlug.trim().toLowerCase();
            resolvedCatId = categories.stream()
                    .filter(c -> c != null && c.getSlug() != null && c.getSlug().trim().toLowerCase().equals(cleanSlug))
                    .map(com.utecoffe.entity.Category::getId)
                    .findFirst()
                    .orElse(null);
        }
        if (resolvedCatId != null) {
            model.addAttribute("products", productService.getProductsByCategory(resolvedCatId));
            model.addAttribute("selectedCategoryId", resolvedCatId);
        } else {
            model.addAttribute("products", productService.getAllAvailable());
        }
        return "customer/menu";
    }

    @GetMapping("/{slug}")
    public String productDetail(
            @PathVariable("slug") String slug,
            jakarta.servlet.http.HttpServletResponse response,
            Model model) {
        try {
            Product product = productService.findBySlugStrict(slug);
            if (product == null) {
                response.setStatus(jakarta.servlet.http.HttpServletResponse.SC_NOT_FOUND);
                model.addAttribute("errorCode", 404);
                model.addAttribute("errorMessage", "Thức uống bạn tìm kiếm không tồn tại hoặc đã ngừng phục vụ.");
                return "error/404";
            }
            model.addAttribute("product", product);
            try {
                model.addAttribute("pairings", recommendationService.getPairingsForProduct(product.getId()));
            } catch (Exception ex) {
                log.warn("Could not load flavor pairings for product {}: {}", product.getId(), ex.getMessage());
            }
            try {
                model.addAttribute("reviews", reviewService.getApprovedReviewsByProduct(product.getId()));
                model.addAttribute("avgRating", reviewService.getProductAverageRating(product.getId()));
            } catch (Exception ex) {
                log.warn("Could not load reviews for product {}: {}", product.getId(), ex.getMessage());
            }

            return "customer/product-detail";
        } catch (Exception e) {
            return "redirect:/menu";
        }
    }

    @GetMapping("/detail/{id}")
    public String productDetailById(@PathVariable("id") Long id) {
        try {
            Product product = productService.getProductById(id);
            if (product == null) {
                return "redirect:/menu";
            }
            return "redirect:/menu/" + product.getSlug();
        } catch (Exception e) {
            return "redirect:/menu";
        }
    }
}
