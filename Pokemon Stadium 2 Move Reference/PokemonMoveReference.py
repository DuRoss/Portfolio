import time
import requests
import json

def PokemonMoveReference():

    # Limits which moves will be collected based on games that were compatible with Pokemon Stadium 2
    # Sorts the source games into a priority that would be most accurate for Pokemon Stadium 2
    VERSION_PRIORITY = ['crystal', 'gold-silver', 'yellow', 'red-blue']
    gen2_pokemon_data = []
    unique_move_cache = {}

    # Loops through each Pokemon available in Pokemon Stadium 2 and gets their data from PokeAPI
    for poke_id in range(1, 252):
        url = f"https://pokeapi.co/api/v2/pokemon/{poke_id}"
        response = requests.get(url)

        # Confirms that the Pokemon's data was found and records move data or prints message that lookup was unsuccessful
        if response.status_code == 200:
            data = response.json()
            name = data['name'].capitalize()
            gen2_moves = []

            for move in data['moves']:

                # Keep only entries from the relevant games
                valid_details = [
                    d for d in move['version_group_details']
                    if d['version_group']['name'] in VERSION_PRIORITY
                ]
                if not valid_details:
                    continue

                # Sort so the preferred version comes first
                valid_details.sort(
                    key=lambda d: VERSION_PRIORITY.index(d['version_group']['name'])
                )

                move_name_api = move['move']['name']
                move_url = move['move']['url']

                # Adds previously recorded moves to a cache to speed up subsequent lookups
                if move_name_api not in unique_move_cache:
                    move_response = requests.get(move_url).json()
                    unique_move_cache[move_name_api] = move_response['type']['name'].capitalize()
                    time.sleep(0.1)

                # One entry per learn method, using the best available version for each move to avoid duplication
                seen_methods = set()
                for detail in valid_details:
                    method = detail['move_learn_method']['name']
                    if method in seen_methods:
                        continue
                    seen_methods.add(method)

                    gen2_moves.append({
                        'move': move_name_api.replace('-', ' ').title(),
                        'type': unique_move_cache[move_name_api],
                        'method': method,
                        'level': detail['level_learned_at'],
                        'version': detail['version_group']['name']
                    })

            method_priority = {
                'level-up': 1,
                'machine': 2,
                'tutor': 3,
                'egg': 4
            }

            gen2_moves.sort(key=lambda x: (
                method_priority.get(x['method'], 5),
                x['level'],
                x['move']
            ))

            gen2_pokemon_data.append({
                'id': poke_id,
                'name': name,
                'learnset': gen2_moves
            })

            print(f"Successfully collected data for ID: {poke_id} | {name}")

        else:
            print(f"Request for {poke_id} was unsuccessful")

        # Pauses the loop for each pass for each Pokemon to not spam PokeAPI with requests
        time.sleep(0.2)

    # Save recorded move data into a json
    with open("stadium2_learnsets.json", "w") as file:
        json.dump(gen2_pokemon_data, file, indent=4)

    # Print message to inform the user that the program is complete
    print("\nAll data saved to stadium2_learnsets.json.")

PokemonMoveReference()
