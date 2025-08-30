# ai-tester-cli

[![CI](https://github.com/syednaveed08/ai-tester-cli/actions/workflows/ci.yml/badge.svg)](https://github.com/syednaveed08/ai-tester-cli/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

> A lightweight, Postman-like **CLI tool** for testing APIs from JSON contracts, with **schema validation**, **auto-generated negative tests**, and **JUnit XML reports** for CI.

---

## ✨ Features
- ✅ Define API tests as simple **JSON contracts**
- ✅ Supports **GET, POST, PUT, PATCH, DELETE**
- ✅ **Schema validation** via [networknt JSON Schema Validator](https://github.com/networknt/json-schema-validator)
- ✅ **Body synthesis** from JSON Schema using [Datafaker](https://www.datafaker.net/)
- ✅ **Negative tests** auto-generated (missing required fields, wrong types, boundary checks, empty arrays)
- ✅ **JUnit XML reports** (CI-friendly)
- ✅ Auth support (Bearer token from environment variable)
- ✅ Works with **Gradle + Java 21**

---

## 📂 Project Structure
