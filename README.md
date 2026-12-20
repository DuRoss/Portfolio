# Portfolio

I originally created this portfolio as part of the capstone for my bachelor's in computer science. I have since added a few recent programs. I hope to showcase some of the work that I've put in to become a better software developer.

## Bookshelf

*Built with: Android*

This is an Android app created in collaboration with a friend of mine. It's designed to keep track of a library of comics, manga, books, and PDFs, which can be opened and read in the app. Bookshelf can also keep track of series of books and saves the user's place in a book or series, so its continue-reading feature can resume on the exact page.

**Features**

- Several options for viewing mode, page turning, size, and magnification
- Multiple themes to choose from
- Presentation adjustments
- An adjustable thumbnail cache

As mentioned above, I worked on this with a friend who came up with the idea. She had trouble finding a good comic book reading app for her tablet, so she decided to make her own. She used Claude AI tools for much of the development. I started by helping with QA testing, troubleshooting, and some coding assistance. I originally wasn't going to include it, but she felt my contribution was important to finishing the app in about a week and a half.

<img src="Bookshelf App/Screenshots/Screenshot_20261219-211630_Bookshelf.png" alt="Screenshot of Bookshelf main dashboard" width="180"> <img src="Bookshelf App/Screenshots/Screenshot_20261219-212139_Bookshelf.png" alt="Screenshot of Bookshelf reader displaying 'The Way of the Househusband" width="180"> <img src="Bookshelf App/Screenshots/Screenshot_20261219-212210_Bookshelf.png" alt="Screenshot of Bookshelf displaying contents for Star Trek: The Next Generation book" width="180"> <img src="Bookshelf App/Screenshots/Screenshot_20261219-212546_Bookshelf.png" alt="Screenshot of Bookshelf settings on main dashboard" width="180"> <img src="Bookshelf App/Screenshots/Screenshot_20261219-212527_Bookshelf.png" alt="Screenshot of Bookshelf theme options" width="180">

## Farkle

*Built with: C++, Python*

This folder holds the files for my *Farkle* programs: the original C++ version, the Python port, and a rules text file. The original version was a final project for a C++ course. The Python version came about because my capstone required me to port a program I had previously made into another language. Since I had a lot of fun making the C++ version and had been practicing Python again recently, I decided to port the game to Python.

Both are text-based versions of the dice game *Farkle*. The rules file can be read by the program, which displays the rules and instructions for the game. Thanks to Python's features and simpler syntax, I was able to finish the port in a single night.

## Pokémon Stadium 2 Move Reference

*Built with: Python, `PokeAPI`, `Streamlit`, `JSON`*

This was an idea I came up with when thinking about modding the N64 game *Pokémon Stadium 2*. I had played the game with a friend, and we were frustrated by the default move choices for our favorite Pokémon. I thought about learning how to make the changes, but I realized that navigating web pages would be frustrating and time-consuming, and collecting move data from that era of the Pokémon franchise would take effort. So I made a Python program that interacts with `PokeAPI`.

### Move Reference Tool

The program pulls move data from the API for each Pokémon in the original game. Once the lookup is complete, it exports a `JSON` file.

- **Wait timer:** Avoids spamming the API.
- **In-memory cache:** Stores the data for each move that is looked up while the program is running. This speeds up collection time when different Pokémon share a move that was already looked up, making each subsequent lookup faster across all 251 Pokémon.

### Streamlit Viewer

A second Python program accompanies the tool and creates a local web app with the `Streamlit` module. The app lets you search for any Pokémon and displays its move list in an easy-to-read way. This was a quick experiment using Claude AI coding tools: I wanted to try building a program entirely with AI coding tools, and I needed a good way to view the `JSON` that the move reference program exports.

<img src="Pokemon%20Stadium%202%20Move%20Reference/WebAppExample.png" alt="Streamlit web app showing a Pokémon's move list" width="600">

## Pokémon Battler

*Built with: Python*

This folder contains the original and upgraded versions of Pokémon Battler. The program began as a way to practice the Python skills I had learned, and I started by recreating the Pokémon battle system. It uses the stats, moves, and interactions from the video game series. I then created an upgraded version for the capstone for my computer science course.

The program is entirely text-based and currently has several Pokémon implemented. The battles contain many of the elements of normal Pokémon battles, using accurate formulas and including critical hits, status conditions, and type effectiveness. It could use many more features, but it is a pretty complex little recreation for what it is.

## Pong

*Built with: Python*

This is another Python practice program. It's a quick recreation of the Atari game *Pong*. It allows two players to control separate paddles and play a game of *Pong*. The game keeps track of the score, and the ball gets faster each time it is struck. It was a simple recreation to test coding a more action-oriented game than Pokémon Battler.
