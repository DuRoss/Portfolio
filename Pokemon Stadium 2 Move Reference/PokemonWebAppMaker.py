import streamlit as st
import pandas as pd
import json

# Load your saved JSON
with open('stadium2_learnsets.json', 'r') as file:
    pokemon_data = json.load(file)

# Lookup so we can find a Pokemon's data by name instantly
pokemon_by_name = {p['name']: p for p in pokemon_data}

# --- Sidebar controls ---
st.sidebar.header("Find a Pokémon")

# Sort options for the dropdown
sort_choice = st.sidebar.radio(
    "Sort by",
    ["Pokédex number", "Name (A-Z)", "Name (Z-A)"]
)

# Text box that narrows down the dropdown as you type
search_text = st.sidebar.text_input("Search by name", placeholder="e.g. char")

# Apply the sort
if sort_choice == "Pokédex number":
    sorted_pokemon = sorted(pokemon_data, key=lambda p: p['id'])
elif sort_choice == "Name (A-Z)":
    sorted_pokemon = sorted(pokemon_data, key=lambda p: p['name'])
else:
    sorted_pokemon = sorted(pokemon_data, key=lambda p: p['name'], reverse=True)

# Apply the search filter (case-insensitive, matches anywhere in the name)
if search_text:
    sorted_pokemon = [
        p for p in sorted_pokemon
        if search_text.strip().lower() in p['name'].lower()
    ]

pokemon_names = [p['name'] for p in sorted_pokemon]

# --- Main display ---
if not pokemon_names:
    st.sidebar.warning("No Pokémon match that search.")
    st.title("Stadium 2 Move Reference")
    st.write("No Pokémon match your search. Try a different name.")
else:
    st.sidebar.caption(f"{len(pokemon_names)} Pokémon shown")

    selected_pokemon = st.sidebar.selectbox(
        "Choose a Pokémon",
        pokemon_names,
        format_func=lambda name: f"#{pokemon_by_name[name]['id']:03d} {name}"
    )

    p = pokemon_by_name[selected_pokemon]
    st.title(f"#{p['id']} - {p['name']}")

    # Convert the learnset list into a Pandas DataFrame for a table
    df = pd.DataFrame(p['learnset'])

    # Display the table interactively (sortable by clicking column headers).
    # Newer Streamlit versions use width="stretch"; older ones use use_container_width.
    try:
        st.dataframe(df, width="stretch")
    except TypeError:
        st.dataframe(df, use_container_width=True)
