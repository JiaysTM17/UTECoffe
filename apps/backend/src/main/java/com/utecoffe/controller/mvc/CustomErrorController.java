package com.utecoffe.controller.mvc;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
public class CustomErrorController implements ErrorController {

    private static final Logger log = LoggerFactory.getLogger(CustomErrorController.class);

    @GetMapping("/access-denied")
    public String accessDenied(HttpServletResponse response, Model model) {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        model.addAttribute("errorCode", 403);
        model.addAttribute("errorMessage", "Tài khoản của bạn không có đủ đặc quyền để truy cập phân hệ quản trị hoặc quầy pha chế này.");
        return "error/403";
    }

    @RequestMapping("/error")
    public String handleError(HttpServletRequest request, Model model) {
        Object status = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        Object errorEx = request.getAttribute(RequestDispatcher.ERROR_EXCEPTION);
        Object requestUri = request.getAttribute(RequestDispatcher.ERROR_REQUEST_URI);

        if (errorEx != null) {
            log.error("Unhandled error at URI: " + requestUri + " - Exception: ", (Throwable) errorEx);
        }

        if (status != null) {
            int statusCode = 500;
            try {
                statusCode = Integer.parseInt(status.toString().trim());
            } catch (NumberFormatException ignored) {}

            if (statusCode == HttpStatus.NOT_FOUND.value()) {
                model.addAttribute("errorCode", 404);
                model.addAttribute("errorMessage", "Trang bạn tìm kiếm không tồn tại hoặc đã được di chuyển.");
                return "error/404";
            } else if (statusCode == HttpStatus.FORBIDDEN.value()) {
                model.addAttribute("errorCode", 403);
                model.addAttribute("errorMessage", "Bạn không có quyền truy cập vào phân hệ này.");
                return "error/403";
            } else if (statusCode == HttpStatus.UNAUTHORIZED.value()) {
                model.addAttribute("errorCode", 401);
                model.addAttribute("errorMessage", "Vui lòng đăng nhập để tiếp tục truy cập.");
                return "error/403";
            } else if (statusCode >= 400 && statusCode < 500) {
                model.addAttribute("errorCode", statusCode);
                model.addAttribute("errorMessage", "Yêu cầu không hợp lệ hoặc tham số chưa chính xác.");
                return "error/404";
            }
        }

        model.addAttribute("errorCode", 500);
        model.addAttribute("errorMessage", "Hệ thống gặp sự cố ngoài ý muốn. Đội ngũ kỹ thuật đang xử lý.");
        return "error/500";
    }
}
