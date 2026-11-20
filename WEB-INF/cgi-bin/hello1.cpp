// hello.cpp
#include <iostream>
#include <cstdlib>

int main() {
    std::cout << "Content-Type: text/plain\r\n\r\n";
    std::cout << "Hello from C++ CGI on Raspberry Pi 5!\n";

    const char* method = std::getenv("REQUEST_METHOD");
    const char* query = std::getenv("QUERY_STRING");

    std::cout << "Method: " << (method ? method : "unknown") << "\n";
    std::cout << "Query string: " << (query ? query : "none") << "\n";

    return 0;
}
