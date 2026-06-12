package com.travel.common;

public class ErrorCode {
    // Auth errors
    public static final String AUTH_001 = "AUTH_001"; // Not logged in or session expired
    public static final String AUTH_002 = "AUTH_002"; // Permission denied
    public static final String AUTH_003 = "AUTH_003"; // Username or password is empty
    public static final String AUTH_004 = "AUTH_004"; // Invalid username or password
    public static final String AUTH_005 = "AUTH_005"; // Account disabled
    public static final String AUTH_006 = "AUTH_006"; // Not an admin account
    public static final String AUTH_007 = "AUTH_007"; // Username already exists
    public static final String AUTH_008 = "AUTH_008"; // Username and password required
    public static final String AUTH_009 = "AUTH_009"; // New password too short
    public static final String AUTH_010 = "AUTH_010"; // Old password incorrect

    // Resource errors
    public static final String RES_001 = "RES_001"; // Resource not found
    public static final String RES_002 = "RES_002"; // Scenic spot not found
    public static final String RES_003 = "RES_003"; // Hotel not found
    public static final String RES_004 = "RES_004"; // Order not found

    // Validation errors
    public static final String VAL_001 = "VAL_001"; // Missing parameters
    public static final String VAL_002 = "VAL_002"; // Comment content required
    public static final String VAL_003 = "VAL_003"; // Title required

    // Room errors
    public static final String ROOM_001 = "ROOM_001"; // Room not found
    public static final String ROOM_002 = "ROOM_002"; // Not a member of this room
    public static final String ROOM_003 = "ROOM_003"; // Room closed

    // Server errors
    public static final String SERVER_ERROR = "SERVER_ERROR"; // Internal server error

    // Payment errors
    public static final String PAY_001 = "PAY_001"; // Payment not found
    public static final String PAY_002 = "PAY_002"; // Payment already processed
    public static final String PAY_003 = "PAY_003"; // Payment expired
    public static final String PAY_004 = "PAY_004"; // Order not in payable state
    public static final String PAY_005 = "PAY_005"; // Refund not allowed
    public static final String PAY_006 = "PAY_006"; // Refund already submitted
}
