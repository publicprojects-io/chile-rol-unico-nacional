# An alternative to the Makefile:
#   cmake -S . -B build/cmake && cmake --build build/cmake && ctest --test-dir build/cmake
cmake_minimum_required(VERSION 3.16)
project(chile_rol_unico_nacional LANGUAGES C)

set(CMAKE_C_STANDARD 11)
set(CMAKE_C_STANDARD_REQUIRED ON)
set(CMAKE_C_EXTENSIONS OFF)

add_library(chile_rol_unico_nacional STATIC src/chile_rol_unico_nacional.c)
target_include_directories(chile_rol_unico_nacional PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/include)
if(NOT MSVC)
  target_compile_options(chile_rol_unico_nacional PRIVATE -Wall -Wextra -Wpedantic -Werror -Wconversion -Wsign-conversion)
endif()

include(CTest)
if(BUILD_TESTING)
  add_executable(test_chile_rol_unico_nacional tests/test_chile_rol_unico_nacional.c)
  target_link_libraries(test_chile_rol_unico_nacional PRIVATE chile_rol_unico_nacional)
  if(NOT MSVC)
    target_compile_options(test_chile_rol_unico_nacional PRIVATE -Wall -Wextra -Wpedantic -Werror -Wconversion -Wsign-conversion)
  endif()
  add_test(NAME test_chile_rol_unico_nacional COMMAND test_chile_rol_unico_nacional)
endif()
