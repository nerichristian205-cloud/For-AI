package com.dssc.controller.auth.admin;

/**
 * Implemented by admin content controllers that can reload their database data
 * when the shell navigates back to them.
 */
public interface AdminRefreshable {

    void refreshData();
}
