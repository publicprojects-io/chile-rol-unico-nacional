cmake_minimum_required(VERSION 3.16)

project(chile_rol_unico_nacional
  VERSION 0.1.1
  DESCRIPTION "Validate the Unique National Role (RUN) of Chile"
  HOMEPAGE_URL "https://github.com/publicprojects-io/chile-rol-unico-nacional/tree/main/implementations/cpp"
  LANGUAGES CXX)

include(GNUInstallDirs)

# The header-only library: link publicprojects::chile_rol_unico_nacional to get the include path and C++17.
add_library(chile_rol_unico_nacional INTERFACE)
add_library(publicprojects::chile_rol_unico_nacional ALIAS chile_rol_unico_nacional)
target_include_directories(chile_rol_unico_nacional INTERFACE
  $<BUILD_INTERFACE:${CMAKE_CURRENT_SOURCE_DIR}/include>
  $<INSTALL_INTERFACE:${CMAKE_INSTALL_INCLUDEDIR}>)
target_compile_features(chile_rol_unico_nacional INTERFACE cxx_std_17)

# cmake --install puts the header and a package configuration in place, so that
# find_package(chile_rol_unico_nacional CONFIG REQUIRED) provides publicprojects::chile_rol_unico_nacional.
install(TARGETS chile_rol_unico_nacional EXPORT chile_rol_unico_nacional-targets)
install(DIRECTORY include/ DESTINATION ${CMAKE_INSTALL_INCLUDEDIR})
install(EXPORT chile_rol_unico_nacional-targets
  FILE chile_rol_unico_nacionalConfig.cmake
  NAMESPACE publicprojects::
  DESTINATION ${CMAKE_INSTALL_LIBDIR}/cmake/chile_rol_unico_nacional)

# The tests build only when this is the top-level project, not when it is fetched by another.
if(CMAKE_SOURCE_DIR STREQUAL CMAKE_CURRENT_SOURCE_DIR)
  option(BUILD_TESTING "Build the tests" ON)
  if(BUILD_TESTING)
    enable_testing()
    add_executable(test_chile_rol_unico_nacional tests/test_chile_rol_unico_nacional.cpp tests/second_unit.cpp)
    target_link_libraries(test_chile_rol_unico_nacional PRIVATE publicprojects::chile_rol_unico_nacional)
    set_target_properties(test_chile_rol_unico_nacional PROPERTIES CXX_EXTENSIONS OFF)
    if(MSVC)
      target_compile_options(test_chile_rol_unico_nacional PRIVATE /W4 /WX /utf-8)
    else()
      target_compile_options(test_chile_rol_unico_nacional PRIVATE -Wall -Wextra -Wpedantic -Werror -Wconversion -Wsign-conversion -Wshadow)
    endif()
    add_test(NAME test_chile_rol_unico_nacional COMMAND test_chile_rol_unico_nacional)
  endif()
endif()
