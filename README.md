🏠 My Smart Pantry Pal

A modern Android application designed to minimize food waste and optimize grocery spending through smart inventory management and AI-powered recipe suggestions.

Developed for CMPT 362 Final Project (Group 20: Anil, Arsh, Andy, Jasleen, Vishwa)

🚀 Project Overview

The core problem we address is the inefficiency of traditional home pantries: duplicate purchases, expired food, and difficulty deciding what to cook.

Smart Pantry Pal solves this by leveraging modern mobile technology:

AI-Powered Scanning: Instantly log purchases by scanning grocery receipts (Future Work: Firebase ML Kit).

Smart Inventory: Track item quantity, categories, and expiration dates (Future Work: Room Database).

Recipe Generation: Connect to the Google Gemini API to suggest recipes based only on the ingredients you currently have.

✅ Show & Tell 1 Milestone: The Foundation

This milestone demonstrates our core architecture, authentication framework, and UI skeleton, proving the technical feasibility of our project.

1. Architectural Blueprint (MVVM)

Our app is built using the Model-View-ViewModel (MVVM) pattern to ensure scalability, testability, and clear separation of concerns.

Key MVVM components successfully implemented by Jasleen:

View: LoginActivity, MainActivity, and all core Fragments (Pantry, Recipes, Budget, Settings).

ViewModel: Handles UI state and communication logic (e.g., AuthViewModel).

Data Layer: The Repository layer is ready to connect the ViewModels to both local (Room) and remote (Firebase) data sources.

2. Backend Integration & Authentication

We have successfully integrated two key Firebase services:

Feature

Contributor(s)

Technology

Demo Proof

Google Sign-in

Anil

Firebase Auth

Full login flow is functional.

Email/Password Auth

Arsh

Firebase Auth

Login and registration pages are functional.

User Data Persistence

Jasleen

Firestore Database

User profile settings (name, preferences) successfully save to a live Firestore collection.

3. Core Feature Components

Feature

Contributor

Achievement for S&T1

AI Recipe Generator

Andy

Integrated Google Gemini 2.5 API to generate full recipes from hard-coded ingredients, demonstrating API feasibility and complex backend connection.

Settings Page

Jasleen

Full UI for user profile and dietary preferences, connected to Firestore for live data saving.

Budget Overview

Vishwa

Complete UI mockup showing overall budget limit, money spent, and an interface for future purchase tracking.

Pantry UI

Arsh

Complete UI for the main pantry list and manual entry/scan buttons.

🚀 Show & Tell 2 Plan: Integration & Delivery

Our next milestone is focused on connecting all these working components and implementing our primary "demo-heavy" features: local persistence and AI scanning.

Future Work Goals

Data Persistence: Implement the Room Database to store all Pantry items, ensuring the app works offline.

AI Receipt Scanning: Implement Firebase ML Kit for on-device text recognition to extract items, quantities, and prices from receipts.

Full Integration: Connect the ML Kit output to the Room Database, the Budget Overview (Vishwa's feature), and the Recipe Generator (Andy's feature).

UI Modernization: Implement a cleaner, modern UI design for a professional user experience.

Next-Generation UI Mockups

These mockups represent the modern, clean design we plan to implement for Show & Tell 2, and show the integrated features working with real data.

Mockup 1: Integrated Pantry View (Room & Firebase DB & Expiration)

This view shows the new modern UI populated with real data from the database, ready to be scanned.

![Pantry View](path/to/your/gif.gif)

Mockup 2: AI Receipt Scanning in Action (Firebase ML Kit)

This screen demonstrates the camera view used for our core ML Kit scanning feature.

![Receipt Scanning](path/to/your/image1.png)

Mockup 3: Smart Recipe Suggestions (Gemini API Live)

This view shows the Gemini-generated recipes populated with high-quality images and real-time filters based on user preferences.

![AI Recipes](path/to/your/image2.png)
