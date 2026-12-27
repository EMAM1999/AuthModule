# Auth Module

A **standalone, reusable authentication and role-based authorization module** for JavaFX desktop applications. Drop-in JAR with a fully working login screen, user management, role management, and a dynamic permission grid — no FXML wiring required.

Designed to be embedded in any JavaFX app that needs:
- User accounts
- Roles with per-page / per-action permissions
- Login UI (Arabic + English, RTL supported)
- Lockout on brute-force attempts
- An audit log

---

## What it gives you

| Feature | Provided |
|---------|----------|
| Login window | ✅ Ready-made (Arabic + English) |
| User management UI | ✅ Table + Add / Edit / Delete / Reset Password |
| Role management UI | ✅ Table + Add / Edit / Delete + Permission Grid |
| Permission model | ✅ Per-page, per-action (`sales:view`, `sales:add`, ...) |
| Password storage | ✅ Salted, iterated SHA-256 |
| Lockout | ✅ 5 attempts → 15 min lock (configurable / disableable) |
| Audit log | ✅ Login success/failure, user created/updated, password change |
| Own database | ✅ Separate `auth.db` so it's independent from your app's data |
| UI exposure | ✅ Return `Pane` to embed, or open in its own `Stage` |
| Language | ✅ Arabic + English, switchable at runtime |

---

## Quick Start

### 1. Add `AuthModule.jar` to your project

### 2. Initialize once at startup

```java
AuthModule auth = AuthModule.initialize(
    new AuthConfig()
        .databasePath("C:\\myapp\\auth_data.db")
        .appName("My Application")
        .logoPath("C:\\myapp\\logo.png")
        .createDefaultAdmin(true)
        .language("ar")                 // "ar" or "en"
);

### 3. Register every page your app supports

```java
auth.registerPage("sales",     "Sales Invoices",   1);
auth.registerPage("items",     "Items",            2);
auth.registerPage("inventory", "Inventory",        3);
// ...
```

### 4. Show login

```java
auth.showLogin(stage, () -> {
    // called only after successful login
    showMainWindow();
});
```

### 5. Check permissions anywhere

```java
if (auth.can("sales:add")) {
    // show the "Add" button
}

auth.require("sales:delete");   // throws AccessDeniedException if not allowed
```

### 6. Embed admin UIs directly (optional)

```java
// As a Pane inside your layout
root.setCenter(auth.getUserManagementPane());

// Or as a window
auth.showUserManagement(stage);
auth.showRoleManagement(stage);
```

---
## Default admin

On first run (with .createDefaultAdmin(true)):
```
username: admin
password: admin123
```
Change immediately via User Management → Change Password.

---

## Architecture

```
Host Application
       │
       │ depends on
       ▼
┌──────────────┐
│  auth-module │ ── has its own SQLite file (auth.db)
│              │
│  Models      │  User, Role, Page, PermissionEntry, RolePermission, AuditLog
│  Services    │  UserService, RoleService, PageService, ...
│  UI          │  LoginView, UserManagementView, RoleManagementView
│  API         │  AuthModule, AuthConfig, AuthSession, Permission
└──────────────┘
```
The host application never touches the auth database directly — everything goes through `AuthModule`.

---

## Database schema
All tables are prefixed `auth_` so they never collide with the host app's tables:

- `auth_users` — accounts
- `auth_roles` — roles
- `auth_pages` — pages the host registered
- `auth_permissions` — one row per (page, action)
- `auth_role_permissions` — role ↔ permission join
- `auth_audit_log` — every auth event

---

## Configuration
`AuthConfig` (fluent):

```java
new AuthConfig()
    .databasePath("...")            // required
    .appName("...")
    .logoPath("...")
    .createDefaultAdmin(true)       // seeds admin/admin123 on first run
    .enableLockout(true)            // default; toggle at runtime too
    .language("ar")                 // "ar" or "en"
```
Runtime overrides on `AuthModule`:
```java
auth.setLanguage(true);                       // true = Arabic
auth.setLockoutEnabled(false);
auth.setPasswordPolicy(8, "^(?=.*[A-Za-z])(?=.*\\d).+$");
```

---

## Requirements

- Java 17+
- JavaFX 17+ (provided — the module does not bundle JavaFX)
- SQLite JDBC (bundled inside the JAR)

---

## Build

Open in NetBeans (Java Class Library) or IntelliJ, add:
- `sqlite-jdbc-*.jar`
- JavaFX modules (`javafx.base`, `javafx.controls`, `javafx.graphics`)

Build → produces `AuthModule.jar` in `dist/`.

---

## Related Repos
- [shopmanager](https://github.com/EMAM1999/ShopManagement) — the app this module was originally built for

---

## License
Private / internal use.

---

## Recommended folder layout on your machine

```
D:\TOP_Projects\Working
├── ShopManagement\ ← repo 1: shopmanager
├── AuthModule\ ← repo 2: auth-module
├── EMAMFX\ ← your UI toolkit (own repo if you want)
└── DatabaseManager\ ← your DB framework (own repo if you want)
```

Each is its own Git repo. `ShopManagement` references `AuthModule.jar` and `DatabaseManager.jar` from `lib/`.

If you want them all versioned together, use **Git submodules**:

```bash
cd ShopManagement
git submodule add ../AuthModule lib/AuthModule-src
git submodule add ../DatabaseManager lib/DatabaseManager-src
```
— but this is optional. For a single-developer desktop project, separate repos + manual lib/*.jar is simpler.


# Import in your maven project
```xml
	<repositories>
		<repository>
		    <id>jitpack.io</id>
		    <url>https://jitpack.io</url>
		</repository>
	</repositories>

	<dependency>
	    <groupId>com.github.emam1999</groupId>
	    <artifactId>AuthModule</artifactId>
	    <version>Tag</version>
	</dependency> 
```