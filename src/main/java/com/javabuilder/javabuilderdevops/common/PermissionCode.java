package com.javabuilder.javabuilderdevops.common;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum PermissionCode {

    USER_READ(Constants.USER_READ, "Read user information"),
    USER_READ_PROFILE(Constants.USER_READ_PROFILE, "Read own profile"),
    USER_DELETE(Constants.USER_DELETE, "Delete user"),
    USER_ASSIGN_ROLE(Constants.USER_ASSIGN_ROLE, "Assign roles to user"),

    ROLE_READ(Constants.ROLE_READ, "Read roles"),
    ROLE_CREATE(Constants.ROLE_CREATE, "Create role"),
    ROLE_ASSIGN_PERMISSION(Constants.ROLE_ASSIGN_PERMISSION, "Assign permissions to role"),

    PERMISSION_READ(Constants.PERMISSION_READ, "Read permissions"),
    PERMISSION_CREATE(Constants.PERMISSION_CREATE, "Create permission"),

    PRODUCT_CREATE(Constants.PRODUCT_CREATE, "Create product"),
    PRODUCT_UPDATE(Constants.PRODUCT_UPDATE, "Update product and stock"),
    PRODUCT_DELETE(Constants.PRODUCT_DELETE, "Delete product"),

    CATEGORY_CREATE(Constants.CATEGORY_CREATE, "Create category"),
    CATEGORY_DELETE(Constants.CATEGORY_DELETE, "Delete category"),

    ORDER_CREATE(Constants.ORDER_CREATE, "Create new order"),
    ORDER_READ_OWN(Constants.ORDER_READ_OWN, "Read own orders"),
    ORDER_CANCEL_OWN(Constants.ORDER_CANCEL_OWN, "Cancel own pending orders"),
    ORDER_READ(Constants.ORDER_READ, "Read all orders"),
    ORDER_CONFIRM(Constants.ORDER_CONFIRM, "Confirm pending orders"),
    ORDER_CANCEL(Constants.ORDER_CANCEL, "Cancel orders"),
    ORDER_REFUND(Constants.ORDER_REFUND, "Refund confirmed orders");

    private final String code;
    private final String description;

    public static final class Constants {
        private Constants() {
        }

        public static final String USER_READ = "USER:READ";
        public static final String USER_READ_PROFILE = "USER:READ_PROFILE";
        public static final String USER_DELETE = "USER:DELETE";
        public static final String USER_ASSIGN_ROLE = "USER:ASSIGN_ROLE";
        public static final String ROLE_READ = "ROLE:READ";
        public static final String ROLE_CREATE = "ROLE:CREATE";
        public static final String ROLE_ASSIGN_PERMISSION = "ROLE:ASSIGN_PERMISSION";
        public static final String PERMISSION_READ = "PERMISSION:READ";
        public static final String PERMISSION_CREATE = "PERMISSION:CREATE";
        public static final String PRODUCT_CREATE = "PRODUCT:CREATE";
        public static final String PRODUCT_UPDATE = "PRODUCT:UPDATE";
        public static final String PRODUCT_DELETE = "PRODUCT:DELETE";
        public static final String CATEGORY_CREATE = "CATEGORY:CREATE";
        public static final String CATEGORY_DELETE = "CATEGORY:DELETE";
        public static final String ORDER_CREATE = "ORDER:CREATE";
        public static final String ORDER_READ_OWN = "ORDER:READ_OWN";
        public static final String ORDER_CANCEL_OWN = "ORDER:CANCEL_OWN";
        public static final String ORDER_READ = "ORDER:READ";
        public static final String ORDER_CONFIRM = "ORDER:CONFIRM";
        public static final String ORDER_CANCEL = "ORDER:CANCEL";
        public static final String ORDER_REFUND = "ORDER:REFUND";
    }
}
