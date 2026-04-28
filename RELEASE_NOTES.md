# Release Notes - v1.1.0

## 🚀 New Features
- **Google Calendar Integration**: Patients can now seamlessly add their booked appointments to their Google Calendar.
- **Role-Based Experience**: Enhanced logic to ensure Patients and Medical Workers see tailored information (e.g., Patients see their own appointments, Workers see the clinic-wide queue).
- **Verification Workflow**: Medical workers can now verify and complete appointments directly through the app.

## ✨ UI/UX Improvements
- **Shimmer Loading Effects**: Added smooth skeleton loading animations to Appointment lists and Worker Queues for a more polished feel.
- **Enhanced Dashboard**: Improved layout constraints and Bottom Navigation behavior for better usability across different screen sizes.
- **Profile Rendering**: Optimized profile image decoding and display, with better fallback handling.
- **Modern Icons**: Refreshed several UI icons and drawing resources for a cleaner look.

## 🛠️ Technical Updates
- **Dependency Upgrades**: Added Google API Client, Google Calendar Services, and GSON HTTP Client libraries.
- **Resource Optimization**: Cleaned up XML layouts and removed redundant tinting logic in vector drawables.
- **Packaging Improvements**: Configured Gradle packaging options to exclude unnecessary META-INF files, reducing APK noise.

## 📦 How to Update
1. Pull the latest changes from the `main` branch.
2. Sync your Gradle files to fetch the new Google API dependencies.
3. Ensure you have the necessary Google Cloud Project configuration if testing Calendar features locally.
