#include <iostream>

int main() {
    // Required header block
    std::cout << "Content-Type: text/plain\r\n\r\n";

    // Body
    std::cout << "CGI OK\n";

    // Logging AFTER headers
    std::cerr << "CGI executed\n";

    return 0;
}

