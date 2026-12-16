# SPDX-FileCopyrightText: 2026 Utilvo (https://utilvo.com)
# SPDX-License-Identifier: MIT

cmake_minimum_required(VERSION 3.15)
project(pdf-ua-inspector VERSION 1.1.1 LANGUAGES C)

include(GNUInstallDirs)
include(CMakePackageConfigHelpers)

option(PDF_UA_INSPECTOR_BUILD_TESTS "Build C99 unit tests for pdf-ua-inspector" OFF)

add_library(pdf_ua_inspector
    esp_idf/pdf_ua_inspector.c
)
add_library(pdf-ua-inspector::pdf_ua_inspector ALIAS pdf_ua_inspector)

set_target_properties(pdf_ua_inspector PROPERTIES
    C_STANDARD 99
    C_STANDARD_REQUIRED ON
    C_EXTENSIONS OFF
    WINDOWS_EXPORT_ALL_SYMBOLS ON
    VERSION ${PROJECT_VERSION}
    SOVERSION 1
)

target_include_directories(pdf_ua_inspector
    PUBLIC
        $<BUILD_INTERFACE:${CMAKE_CURRENT_SOURCE_DIR}/esp_idf/include>
        $<INSTALL_INTERFACE:${CMAKE_INSTALL_INCLUDEDIR}>
)

install(TARGETS pdf_ua_inspector
    EXPORT pdf-ua-inspectorTargets
    ARCHIVE DESTINATION ${CMAKE_INSTALL_LIBDIR}
    LIBRARY DESTINATION ${CMAKE_INSTALL_LIBDIR}
    RUNTIME DESTINATION ${CMAKE_INSTALL_BINDIR}
)

install(FILES esp_idf/include/pdf_ua_inspector.h
    DESTINATION ${CMAKE_INSTALL_INCLUDEDIR}
)

install(EXPORT pdf-ua-inspectorTargets
    FILE pdf-ua-inspectorTargets.cmake
    NAMESPACE pdf-ua-inspector::
    DESTINATION ${CMAKE_INSTALL_LIBDIR}/cmake/pdf-ua-inspector
)

configure_package_config_file(
    ${CMAKE_CURRENT_SOURCE_DIR}/cmake/pdf-ua-inspectorConfig.cmake.in
    ${CMAKE_CURRENT_BINARY_DIR}/pdf-ua-inspectorConfig.cmake
    INSTALL_DESTINATION ${CMAKE_INSTALL_LIBDIR}/cmake/pdf-ua-inspector
)

write_basic_package_version_file(
    ${CMAKE_CURRENT_BINARY_DIR}/pdf-ua-inspectorConfigVersion.cmake
    VERSION ${PROJECT_VERSION}
    COMPATIBILITY SameMajorVersion
)

install(FILES
    ${CMAKE_CURRENT_BINARY_DIR}/pdf-ua-inspectorConfig.cmake
    ${CMAKE_CURRENT_BINARY_DIR}/pdf-ua-inspectorConfigVersion.cmake
    DESTINATION ${CMAKE_INSTALL_LIBDIR}/cmake/pdf-ua-inspector
)

if(PDF_UA_INSPECTOR_BUILD_TESTS)
    enable_testing()
    add_executable(test_pdf_ua_inspector test/test_c99.c)
    target_link_libraries(test_pdf_ua_inspector PRIVATE pdf_ua_inspector)
    add_test(NAME test_pdf_ua_inspector COMMAND test_pdf_ua_inspector)
endif()
