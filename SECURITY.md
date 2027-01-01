# Security Policy

## Supported versions
The SignalKit app is pre-release software. Only the latest commit on `main` receives fixes.

## Reporting a vulnerability
Please **do not open a public issue** for security problems. Report them privately through GitHub: **Security → Report a vulnerability** on this repository (private vulnerability reporting).

Please include the affected version or commit, steps to reproduce, and impact. **Do not include real messages, phone numbers or financial data**; use synthetic examples.

## Scope
In scope:
- anything that lets message content, sender numbers or extracted values leave the device
- content that reaches logs or exceptions
- bypasses of the allow-list or sensitive-content filter
- exposure of stored data to other apps

Design notes: the app has no INTERNET permission, excludes its data from cloud backup and blocks screen capture by default. Collection and filtering come from the [SignalKit SDK](https://github.com/codeByWooChan/signalkit-sdk).
