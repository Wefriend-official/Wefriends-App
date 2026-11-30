# WeFriend (Android)

Kotlin + Jetpack Compose social app powered by Firebase Authentication (Google Sign-In via Jetpack Credential Manager) and Cloud Firestore.

## Features
- **Google Sign-In**: Real Firebase Authentication via Android Credential Manager with automatic session persistence and clean sign-out.
- **Explore & Nearby Discovery**: Device location permission flow with consent dialog, Satellite/Street map preview, discovery radius slider (1–5 km), visibility & invisible mode toggles, real-time nearby profiles filtered by approximate ~1 km haversine distance, and live friend requests.
- **Groups & Group Chat**: Join/leave public communities, create custom emoji groups, invite members as admin, and exchange real-time messages and compressed photos in group chats.
- **Private Chats, Notes & Call Signaling**: Real-time 1-on-1 direct messaging, reactions, message unsend, live friend Notes, and Firestore-backed audio/video call signaling with live ring/accept/decline/end states and call logs.
- **Plans & Posts**: Private meetup posts with Material 3 Date & Time pickers, optional photo uploads, real-time likes, and friend-only recipient visibility (`Send a post`).
- **Family Centre**: SHA-256 hashed phone contact rules that mutually hide matching accounts across Explore discovery and Companion listings.
- **Companion**: 18+ full-day companionship listings (10 AM–6 PM) with 20% platform fee info, Firestore-backed booking requests, completion tracking, verified booking star ratings, and opt-in listings.
- **Profile & Stories**: Instagram Dark / Light themes, Android Photo Picker avatar/cover uploads, and 24-hour interactive Stories with likes and real viewer tracking.
- **Privacy & Safety**: Discovery visibility controls, Invisible mode, coarse location consent terms, and saved location clearing.
