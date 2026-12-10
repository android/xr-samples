/*
 * Copyright 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.example.museumguide.data

object MuseumCatalogDataSource {

    /** Artwork numbered from oldest to newest. */
    val artworks: List<Artwork> = listOf(
        Artwork(
            id = "mona_lisa",
            catalogNumber = 1,
            title = "Mona Lisa",
            artist = "Leonardo da Vinci",
            artistLifespan = "1452–1519 (Italy)",
            yearPainted = "c. 1503–1519",
            artworkType = "High Renaissance half-length oil portrait on poplar wood panel",
            medium = "Oil on poplar panel",
            dimensions = "79.4 cm × 53.4 cm (31.3 in × 21.0 in)",
            movement = "Italian High Renaissance",
            museumLocation = "Musée du Louvre, Paris",
            artistGender = "Male",
            artistNationality = "Italian",
            subjectCategory = "Portrait",
            movementGroup = "Italian Renaissance",
            mediumGroup = "Oil on panel",
            placePainted = "Florence, Italy, Europe",
            assetPath = "artworks/mona_lisa.jpg",
            visualDescriptors = "Portrait of a dark haired woman seated " +
                "with a faint smile, no visible eyebrows, a thin dark veil over long dark hair, " +
                "a dark dress, and her right hand resting over her left at the bottom, before " +
                "a hazy blue-green landscape of winding paths, water, and a small bridge",
            artworkSummary = "Begun in Florence and refined for years, Mona Lisa is celebrated " +
                "for Leonardo's sfumato glazing—ultra-thin translucent oil layers that soften " +
                "Lisa Gherardini's eyes and mouth so her expression seems alive.",
            artistBio = "Leonardo da Vinci was the Italian Renaissance polymath—painter, " +
                "anatomist, and engineer—whose optical studies transformed portraiture.",
        ),
        Artwork(
            id = "hunters_in_the_snow",
            catalogNumber = 2,
            title = "The Hunters in the Snow",
            artist = "Pieter Bruegel the Elder",
            artistLifespan = "c. 1525–1569 (Flanders)",
            yearPainted = "1565",
            artworkType = "Northern Renaissance winter landscape in oil on oak panel",
            medium = "Oil on oak panel",
            dimensions = "117 cm × 162 cm (46 in × 64 in)",
            movement = "Northern Renaissance",
            museumLocation = "Kunsthistorisches Museum, Vienna",
            artistGender = "Male",
            artistNationality = "Flemish",
            subjectCategory = "Landscape",
            movementGroup = "Northern Renaissance",
            mediumGroup = "Oil on panel",
            placePainted = "Brussels, Belgium, Europe",
            assetPath = "artworks/hunters_in_the_snow.jpg",
            visualDescriptors = "Snowy hilltop with three hunters and their dogs walking past " +
                "bare trees, skaters on frozen green ponds in the valley below, and jagged " +
                "mountains beyond",
            artworkSummary = "Part of a series on the seasons, it follows tired hunters " +
                "returning with a single fox while villagers below skate, cook, and work through " +
                "a Flemish winter.",
            artistBio = "Pieter Bruegel the Elder was a leading Flemish painter of the 16th " +
                "century, known for wide landscapes and lively scenes of village life.",
        ),
        Artwork(
            id = "view_of_toledo",
            catalogNumber = 3,
            title = "View of Toledo",
            artist = "El Greco",
            artistLifespan = "1541–1614 (Crete and Spain)",
            yearPainted = "c. 1599–1600",
            artworkType = "Mannerist landscape in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "121.3 cm × 108.6 cm (47.8 in × 42.8 in)",
            movement = "Mannerism",
            museumLocation = "Metropolitan Museum of Art, New York",
            artistGender = "Male",
            artistNationality = "Greek (Cretan; worked in Spain)",
            subjectCategory = "Landscape",
            movementGroup = "Mannerism",
            mediumGroup = "Oil on canvas",
            placePainted = "Toledo, Spain, Europe",
            assetPath = "artworks/view_of_toledo.jpg",
            visualDescriptors = "Stormy dark blue sky with glowing white clouds over a hilltop " +
                "city of gray buildings, with bright green hills, a river, and a bridge below",
            artworkSummary = "One of the few pure landscapes in Spanish art of its time, it " +
                "rearranges Toledo's buildings for drama beneath a turbulent, electric sky.",
            artistBio = "Born Doménikos Theotokópoulos in Crete, El Greco trained as an icon " +
                "painter there and worked in Venice and Rome before settling in Toledo, where " +
                "his stretched figures and vivid color stood apart.",
        ),
        Artwork(
            id = "squirrels_in_a_plane_tree",
            catalogNumber = 4,
            title = "Squirrels in a Plane Tree",
            artist = "Abu'l Hasan and Mansur (attributed)",
            artistLifespan = "1589–c. 1630; Mansur active c. 1590–1624 (Mughal India)",
            yearPainted = "c. 1610",
            artworkType = "Mughal album painting in opaque watercolor on paper",
            medium = "Opaque watercolor and gold on paper",
            dimensions = "36.2 cm × 22.5 cm (14.3 in × 8.9 in); " +
                "album page 47 cm × 32.2 cm (18.5 in × 12.7 in)",
            movement = "Mughal miniature painting",
            museumLocation = "British Library, London",
            artistGender = "Male",
            artistNationality = "Indian (Mughal)",
            subjectCategory = "Animals & nature",
            movementGroup = "Persian & Mughal miniature",
            mediumGroup = "Watercolor/gouache on paper",
            placePainted = "Mughal court, India, Asia",
            assetPath = "artworks/squirrels_in_a_plane_tree.jpg",
            visualDescriptors = "Tall plane tree with a twisting pale trunk full of small " +
                "squirrels, dark green and orange leaves on a gold background, and a hunter " +
                "climbing the trunk",
            artworkSummary = "Painted at Emperor Jahangir's court, the tree teems with squirrels " +
                "and birds drawn with a naturalist's precision while a hunter tries to climb up " +
                "toward them.",
            artistBio = "Emperor Jahangir honored Abu'l Hasan, son of the Persian painter Aqa " +
                "Riza, as Nadir al-Zaman (Wonder of the Age), and Mansur, his great painter of " +
                "animals and birds, as Nadir al-Asr.",
        ),
        Artwork(
            id = "girl_with_pearl_earring",
            catalogNumber = 5,
            title = "Girl with a Pearl Earring",
            artist = "Johannes Vermeer",
            artistLifespan = "1632–1675 (Netherlands)",
            yearPainted = "c. 1665",
            artworkType = "Dutch Golden Age tronie (character study) in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "44.5 cm × 39 cm (17.5 in × 15.4 in)",
            movement = "Dutch Golden Age",
            museumLocation = "Mauritshuis, The Hague",
            artistGender = "Male",
            artistNationality = "Dutch",
            subjectCategory = "Portrait",
            movementGroup = "Baroque",
            mediumGroup = "Oil on canvas",
            placePainted = "Delft, Netherlands, Europe",
            assetPath = "artworks/girl_with_pearl_earring.jpg",
            visualDescriptors = "Head-and-shoulders view of a young woman glancing back over her " +
                "left shoulder with lips slightly parted, a bright blue and yellow turban, a " +
                "luminous teardrop pearl earring, and a plain pitch-black background with no " +
                "hands and no landscape",
            artworkSummary = "Rather than a commissioned portrait, this work is a Dutch tronie—a " +
                "study of expression and costume. Vermeer renders the pearl with just two " +
                "strokes of lead white: a bright highlight above and the reflection of her " +
                "collar below.",
            artistBio = "Johannes Vermeer spent his career in Delft, leaving fewer than forty " +
                "surviving paintings revered for crystalline northern light and ultramarine " +
                "blue.",
        ),
        Artwork(
            id = "banana_flower_and_fruit",
            catalogNumber = 6,
            title = "Banana Flower and Fruit",
            artist = "Maria Sibylla Merian",
            artistLifespan = "1647–1717 (Germany and the Netherlands)",
            yearPainted = "1705",
            artworkType = "Hand-colored etching and engraving from a natural history book",
            medium = "Hand-colored etching and engraving on paper",
            dimensions = "39.5 cm × 29.5 cm (15.6 in × 11.6 in)",
            movement = "Scientific illustration (hand-colored etching and engraving)",
            museumLocation = "Rijksmuseum, Amsterdam",
            artistGender = "Female",
            artistNationality = "German",
            subjectCategory = "Animals & nature",
            movementGroup = "Scientific illustration",
            mediumGroup = "Print (engraving/woodblock)",
            placePainted = "Amsterdam, Netherlands, Europe",
            assetPath = "artworks/banana_flower_and_fruit.jpg",
            visualDescriptors = "Botanical print of a hanging bunch of yellow bananas above a " +
                "large red flower bud, with a moth and a caterpillar, on a cream page",
            artworkSummary = "This plate from Merian's Metamorphosis of the Insects of Surinam " +
                "shows a banana flower and fruit with the moth and caterpillar she watched " +
                "living on it.",
            artistBio = "Maria Sibylla Merian sailed to Suriname in 1699 to study insects and " +
                "plants firsthand, and her illustrated books helped found the study of insect " +
                "life cycles.",
        ),
        Artwork(
            id = "great_wave",
            catalogNumber = 7,
            title = "The Great Wave off Kanagawa",
            artist = "Katsushika Hokusai",
            artistLifespan = "1760–1849 (Japan)",
            yearPainted = "c. 1830–1832",
            artworkType = "Ukiyo-e polychrome woodblock print (nishiki-e) on paper",
            medium = "Polychrome woodblock print; ink and color on paper",
            dimensions = "25.7 cm × 37.9 cm (10.1 in × 14.9 in)",
            movement = "Edo-period Ukiyo-e",
            museumLocation = "Metropolitan Museum of Art, New York",
            artistGender = "Male",
            artistNationality = "Japanese",
            subjectCategory = "Seascape",
            movementGroup = "Ukiyo-e",
            mediumGroup = "Print (engraving/woodblock)",
            placePainted = "Edo (Tokyo), Japan, Asia",
            assetPath = "artworks/great_wave.jpg",
            visualDescriptors = "Wide woodblock print of a huge dark blue wave curling over from " +
                "the left with claw-like white foam fingers, three long narrow boats with " +
                "crouching rowers below it, a small snow-capped Mount Fuji low in the center " +
                "background, a pale yellowish sky, and a text box in the top-left corner",
            artworkSummary = "The best-known print of Hokusai's Thirty-six Views of Mount Fuji " +
                "marries Japanese woodblock linework with imported Prussian blue pigment and " +
                "low-horizon perspective, framing Mount Fuji beneath a towering offshore wave.",
            artistBio = "Katsushika Hokusai worked for about seven decades, mostly in Edo; " +
                "already famous for his Hokusai Manga, he reinvented the landscape print in his " +
                "seventies and later inspired European artists, including the Impressionists.",
        ),
        Artwork(
            id = "red_fuji",
            catalogNumber = 8,
            title = "Fine Wind, Clear Morning",
            artist = "Katsushika Hokusai",
            artistLifespan = "1760–1849 (Japan)",
            yearPainted = "c. 1830–1832",
            artworkType = "Ukiyo-e polychrome woodblock print (nishiki-e) on paper",
            medium = "Polychrome woodblock print; ink and color on paper",
            dimensions = "About 24 cm × 36 cm (9.4 in × 14.2 in)",
            movement = "Edo-period Ukiyo-e (Thirty-six Views of Mount Fuji)",
            museumLocation = "Metropolitan Museum of Art, New York",
            artistGender = "Male",
            artistNationality = "Japanese",
            subjectCategory = "Landscape",
            movementGroup = "Ukiyo-e",
            mediumGroup = "Print (engraving/woodblock)",
            placePainted = "Edo (Tokyo), Japan, Asia",
            assetPath = "artworks/red_fuji.jpg",
            visualDescriptors = "Wide print of a huge red-brown Mount Fuji with streaks of snow " +
                "at the top and dark green forest at its base, rising against a deep blue sky " +
                "with rows of small white clouds",
            artworkSummary = "Also known as Red Fuji, and catalogued by the Met as South Wind, " +
                "Clear Sky, this print from Thirty-six Views of Mount Fuji captures the mountain " +
                "glowing red in early morning light in late summer or early autumn.",
            artistBio = "Katsushika Hokusai worked for about seven decades, mostly in Edo; " +
                "already famous for his Hokusai Manga, he reinvented the landscape print in his " +
                "seventies and later inspired European artists, including the Impressionists.",
        ),
        Artwork(
            id = "great_bridge_at_sanjo",
            catalogNumber = 9,
            title = "The Great Bridge at Sanjō, Kyoto",
            artist = "Utagawa Hiroshige",
            artistLifespan = "1797–1858 (Japan)",
            yearPainted = "c. 1833–1834",
            artworkType = "Ukiyo-e polychrome woodblock print (nishiki-e) on paper",
            medium = "Polychrome woodblock print; ink and color on paper",
            dimensions = "About 24 cm × 36 cm (9.4 in × 14.2 in)",
            movement = "Edo-period Ukiyo-e (Fifty-three Stations of the Tōkaidō, print 55 of 55)",
            museumLocation = "Metropolitan Museum of Art, New York",
            artistGender = "Male",
            artistNationality = "Japanese",
            subjectCategory = "Cityscape",
            movementGroup = "Ukiyo-e",
            mediumGroup = "Print (engraving/woodblock)",
            placePainted = "Edo (Tokyo), Japan, Asia",
            assetPath = "artworks/great_bridge_at_sanjo.jpg",
            visualDescriptors = "Wide print of a long wooden bridge with red railings crossing a " +
                "river, small travelers walking across, and blue and red mountains behind the " +
                "city",
            artworkSummary = "The last print in Hiroshige's Fifty-three Stations of the Tōkaidō " +
                "shows travelers arriving in Kyoto across the Sanjō Bridge at the end of the " +
                "road from Edo.",
            artistBio = "Utagawa Hiroshige was a master of the landscape print, famous for " +
                "capturing weather, seasons, and the travelers on Japan's great highways.",
        ),
        Artwork(
            id = "laso_indian_potter",
            catalogNumber = 10,
            title = "The Indian Potter",
            artist = "Francisco Laso",
            artistLifespan = "1823–1869 (Peru)",
            yearPainted = "1855",
            artworkType = "Peruvian academic portrait in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "About 138 cm × 88 cm (54.3 in × 34.6 in)",
            movement = "19th-century Peruvian painting (Indigenismo precursor)",
            museumLocation = "Pinacoteca Municipal Ignacio Merino, Lima",
            artistGender = "Male",
            artistNationality = "Peruvian",
            subjectCategory = "Portrait",
            movementGroup = "Academic",
            mediumGroup = "Oil on canvas",
            placePainted = "Paris, France, Europe",
            assetPath = "artworks/laso_indian_potter.jpg",
            visualDescriptors = "Standing man in a long black poncho and wide black hat with " +
                "woven striped ribbons, holding a reddish clay vessel shaped like a seated " +
                "figure, against a plain gray background",
            artworkSummary = "Also known as Inhabitant of the Cordilleras of Peru, this painting " +
                "presents an Andean man solemnly holding an ancient Moche vessel of a bound " +
                "captive, linking Peru's Indigenous people to their pre-Columbian past.",
            artistBio = "Born in Tacna and trained in Europe, Francisco Laso was among the first " +
                "Peruvian painters to make Indigenous Andean people the dignified subjects of " +
                "major paintings.",
        ),
        Artwork(
            id = "el_cotopaxi",
            catalogNumber = 11,
            title = "El Cotopaxi",
            artist = "Rafael Troya",
            artistLifespan = "1845–1920 (Ecuador)",
            yearPainted = "1874",
            artworkType = "Andean scientific landscape oil painting on canvas",
            medium = "Oil on canvas",
            dimensions = "93 cm × 161 cm (36.6 in × 63.4 in)",
            movement = "19th-century Latin American landscape painting",
            museumLocation = "Museo Nacional del Ecuador (MuNa), Quito",
            artistGender = "Male",
            artistNationality = "Ecuadorian",
            subjectCategory = "Landscape",
            movementGroup = "Romanticism",
            mediumGroup = "Oil on canvas",
            placePainted = "Ecuador, South America",
            assetPath = "artworks/el_cotopaxi.jpg",
            visualDescriptors = "Wide landscape with a snow-capped cone volcano on the left, a " +
                "rocky river valley and distant snowy peaks, a figure resting under a " +
                "gnarled tree with white sheep on the right",
            artworkSummary = "Subtitled View of the Eastern Cordillera from Tiopullo, Troya's " +
                "canvas depicts Cotopaxi from the Tiopullo highlands with near-scientific " +
                "precision, recording the snow-capped volcano, the river valley below, and the " +
                "peaks of the Eastern Cordillera beyond.",
            artistBio = "Born in Ibarra, Ecuador, Rafael Troya accompanied German geologists " +
                "Wilhelm Reiss and Alphons Stübel on their survey of the Andes, painting " +
                "volcano landscapes that helped define Ecuadorian national identity.",
        ),
        Artwork(
            id = "still_life_with_fruit",
            catalogNumber = 12,
            title = "Still Life with Fruit",
            artist = "Hermenegildo Bustos",
            artistLifespan = "1832–1907 (Mexico)",
            yearPainted = "1874",
            artworkType = "Mexican still life in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "43.3 cm × 35.3 cm (17 in × 13.9 in)",
            movement = "Mexican popular realism (still life)",
            museumLocation = "Museo Nacional de Arte (MUNAL), Mexico City",
            artistGender = "Male",
            artistNationality = "Mexican",
            subjectCategory = "Flowers & still life",
            movementGroup = "Realism",
            mediumGroup = "Oil on canvas",
            placePainted = "Purísima del Rincón, Guanajuato, Mexico, North & Central America",
            assetPath = "artworks/still_life_with_fruit.jpg",
            visualDescriptors = "Rows of fruits on a cream background, including a watermelon " +
                "slice, a pomegranate, a papaya, peppers, and a banana, with a tiny frog and a " +
                "scorpion",
            artworkSummary = "In Bodegón con frutas (con alacrán y rana), Bustos lined up the " +
                "fruits of his region like specimens, adding a small frog and scorpion, and " +
                "painted each one with patient, almost scientific care.",
            artistBio = "Hermenegildo Bustos was a largely self-taught painter from Guanajuato, " +
                "best known for small, honest portraits of the people of his town.",
        ),
        Artwork(
            id = "sunday_grande_jatte",
            catalogNumber = 13,
            title = "A Sunday on La Grande Jatte",
            artist = "Georges Seurat",
            artistLifespan = "1859–1891 (France)",
            yearPainted = "1884–1886",
            artworkType = "Neo-Impressionist / Pointillist genre scene oil painting on canvas",
            medium = "Oil on canvas",
            dimensions = "207.5 cm × 308.1 cm (81.7 in × 121.3 in)",
            movement = "Neo-Impressionism (Pointillism)",
            museumLocation = "Art Institute of Chicago, Chicago",
            artistGender = "Male",
            artistNationality = "French",
            subjectCategory = "Genre scene",
            movementGroup = "Post-Impressionism",
            mediumGroup = "Oil on canvas",
            placePainted = "Paris, France, Europe",
            assetPath = "artworks/sunday_grande_jatte.jpg",
            visualDescriptors = "Sunlit Parisian riverbank park filled with people holding " +
                "parasols, woman in bustle skirt on right, painted in tiny optical dots",
            artworkSummary = "Titled A Sunday on La Grande Jatte — 1884 by the Art Institute, " +
                "it was built over two years from sketches along the Seine, with thousands of " +
                "tiny adjacent dots of pure pigment so colors blend optically in the viewer's " +
                "eye.",
            artistBio = "French Neo-Impressionist Georges Seurat united classical frieze-like " +
                "geometry with nineteenth-century optical color theory.",
        ),
        Artwork(
            id = "cafe_terrace_at_night",
            catalogNumber = 14,
            title = "Café Terrace at Night",
            artist = "Vincent van Gogh",
            artistLifespan = "1853–1890 (Netherlands)",
            yearPainted = "1888",
            artworkType = "Post-Impressionist night scene in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "80.7 cm × 65.3 cm (31.8 in × 25.7 in)",
            movement = "Post-Impressionism",
            museumLocation = "Kröller-Müller Museum, Otterlo",
            artistGender = "Male",
            artistNationality = "Dutch",
            subjectCategory = "Cityscape",
            movementGroup = "Post-Impressionism",
            mediumGroup = "Oil on canvas",
            placePainted = "Arles, France, Europe",
            assetPath = "artworks/cafe_terrace_at_night.jpg",
            visualDescriptors = "Bright yellow café terrace under an awning on a cobblestone " +
                "street at night, with small tables and people, and a dark blue sky full of " +
                "stars",
            artworkSummary = "Catalogued by the Kröller-Müller as Terrace of a Café at Night " +
                "(Place du Forum), it was painted on the spot in Arles and was Van Gogh's first " +
                "starry sky, a night scene without black that sets blue, violet, and green " +
                "around a sulphur-yellow terrace.",
            artistBio = "Vincent van Gogh produced about 860 oil paintings in a single decade, " +
                "using bold color and expressive brushstrokes that shaped modern art.",
        ),
        Artwork(
            id = "starry_night",
            catalogNumber = 15,
            title = "The Starry Night",
            artist = "Vincent van Gogh",
            artistLifespan = "1853–1890 (Netherlands)",
            yearPainted = "June 1889",
            artworkType = "Post-Impressionist nocturnal landscape oil painting on canvas",
            medium = "Oil on canvas",
            dimensions = "73.7 cm × 92.1 cm (29 in × 36.25 in)",
            movement = "Post-Impressionism",
            museumLocation = "Museum of Modern Art (MoMA), New York",
            artistGender = "Male",
            artistNationality = "Dutch",
            subjectCategory = "Landscape",
            movementGroup = "Post-Impressionism",
            mediumGroup = "Oil on canvas",
            placePainted = "Saint-Rémy-de-Provence, France, Europe",
            assetPath = "artworks/starry_night.jpg",
            visualDescriptors = "Night landscape with a deep blue sky full of large swirling " +
                "spirals, glowing yellow stars with halos, a bright orange-yellow crescent moon " +
                "at the top right, a tall dark flame-shaped cypress tree rising on the left, and " +
                "a small village with a church spire among blue rolling hills below",
            artworkSummary = "Based on the pre-dawn view east from his asylum window but painted " +
                "by day in his Saint-Rémy studio, The Starry Night pairs a turbulent impasto sky " +
                "with an imagined village and a dark cypress.",
            artistBio = "Dutch Post-Impressionist Vincent van Gogh produced over two thousand " +
                "works in a single decade, laying the foundation for modern Expressionism.",
        ),
        Artwork(
            id = "almond_blossom",
            catalogNumber = 16,
            title = "Almond Blossom",
            artist = "Vincent van Gogh",
            artistLifespan = "1853–1890 (Netherlands)",
            yearPainted = "1890",
            artworkType = "Post-Impressionist flower painting in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "73.3 cm × 92.4 cm (28.9 in × 36.4 in)",
            movement = "Post-Impressionism (flower painting)",
            museumLocation = "Van Gogh Museum, Amsterdam",
            artistGender = "Male",
            artistNationality = "Dutch",
            subjectCategory = "Flowers & still life",
            movementGroup = "Post-Impressionism",
            mediumGroup = "Oil on canvas",
            placePainted = "Saint-Rémy-de-Provence, France, Europe",
            assetPath = "artworks/almond_blossom.jpg",
            visualDescriptors = "Branches of white almond blossoms spreading across a bright " +
                "turquoise-blue sky, seen from below",
            artworkSummary = "Van Gogh painted these blossoming branches to celebrate the birth " +
                "of his nephew and namesake, a symbol of new life inspired by Japanese prints.",
            artistBio = "Vincent van Gogh produced about 860 oil paintings in a single decade, " +
                "using bold color and expressive brushstrokes that shaped modern art.",
        ),
        Artwork(
            id = "irises",
            catalogNumber = 17,
            title = "Irises",
            artist = "Vincent van Gogh",
            artistLifespan = "1853–1890 (Netherlands)",
            yearPainted = "1890",
            artworkType = "Post-Impressionist still life in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "92.7 cm × 73.9 cm (36.5 in × 29.1 in)",
            movement = "Post-Impressionism (floral still life)",
            museumLocation = "Van Gogh Museum, Amsterdam",
            artistGender = "Male",
            artistNationality = "Dutch",
            subjectCategory = "Flowers & still life",
            movementGroup = "Post-Impressionism",
            mediumGroup = "Oil on canvas",
            placePainted = "Saint-Rémy-de-Provence, France, Europe",
            assetPath = "artworks/irises.jpg",
            visualDescriptors = "Bouquet of purple-blue irises with long green leaves in a " +
                "yellow-brown vase on a bright yellow background",
            artworkSummary = "Painted in his last weeks at the asylum in Saint-Rémy, Van Gogh " +
                "set violet irises against yellow to make the contrasting colors sing.",
            artistBio = "Vincent van Gogh produced about 860 oil paintings in a single decade, " +
                "using bold color and expressive brushstrokes that shaped modern art.",
        ),
        Artwork(
            id = "surprised_tiger",
            catalogNumber = 18,
            title = "Surprised!",
            artist = "Henri Rousseau",
            artistLifespan = "1844–1910 (France)",
            yearPainted = "1891",
            artworkType = "Naïve jungle painting in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "129.8 cm × 161.9 cm (51.1 in × 63.7 in)",
            movement = "Naïve Art",
            museumLocation = "National Gallery, London",
            artistGender = "Male",
            artistNationality = "French",
            subjectCategory = "Animals & nature",
            movementGroup = "Naïve art",
            mediumGroup = "Oil on canvas",
            placePainted = "Paris, France, Europe",
            assetPath = "artworks/surprised_tiger.jpg",
            visualDescriptors = "Striped orange tiger crouching in dense green and yellow jungle " +
                "grasses, leaves bending in the wind and rain, and a gray stormy sky",
            artworkSummary = "Also known as Tiger in a Tropical Storm, Rousseau's first jungle " +
                "painting shows a tiger crouching in a lightning storm, a wild scene imagined " +
                "from visits to the Jardin des Plantes and illustrated books.",
            artistBio = "Henri Rousseau, a self-taught painter who worked as a Paris toll " +
                "collector, never left France but became famous for his dreamlike jungles.",
        ),
        Artwork(
            id = "the_scream",
            catalogNumber = 19,
            title = "The Scream",
            artist = "Edvard Munch",
            artistLifespan = "1863–1944 (Norway)",
            yearPainted = "1893",
            artworkType = "Symbolist / Proto-Expressionist mixed-media work on cardboard",
            medium = "Tempera and crayon on cardboard",
            dimensions = "91 cm × 73.5 cm (35.8 in × 28.9 in)",
            movement = "Symbolism and Expressionism",
            museumLocation = "National Museum, Oslo",
            artistGender = "Male",
            artistNationality = "Norwegian",
            subjectCategory = "Figure (expressive)",
            movementGroup = "Expressionism",
            mediumGroup = "Tempera/mixed media",
            placePainted = "Berlin, Germany, Europe",
            assetPath = "artworks/the_scream.jpg",
            visualDescriptors = "Figure clasping both hands to hollow cheeks on a diagonal road " +
                "with a railing beneath a swirling orange and red sky over a dark blue fjord",
            artworkSummary = "Recalling an evening walk above the Kristiania (Oslo) fjord when " +
                "the clouds turned blood red and he sensed a scream passing through nature, " +
                "Munch makes the landscape ripple around the central figure.",
            artistBio = "Norwegian pioneer Edvard Munch translated inner psychological states " +
                "into undulating lines and bold color that shaped twentieth-century Expressionism.",
        ),
        Artwork(
            id = "caipira_picando_fumo",
            catalogNumber = 20,
            title = "Caipira Picando Fumo",
            artist = "José Ferraz de Almeida Júnior",
            artistLifespan = "1850–1899 (Brazil)",
            yearPainted = "1893",
            artworkType = "Brazilian Realist genre painting in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "202 cm × 141 cm (79.5 in × 55.5 in)",
            movement = "Brazilian Realism",
            museumLocation = "Pinacoteca de São Paulo, São Paulo",
            artistGender = "Male",
            artistNationality = "Brazilian",
            subjectCategory = "Genre scene",
            movementGroup = "Realism",
            mediumGroup = "Oil on canvas",
            placePainted = "São Paulo state, Brazil, South America",
            assetPath = "artworks/caipira_picando_fumo.jpg",
            visualDescriptors = "Barefoot man in a white shirt and rolled-up gray-brown trousers " +
                "seated on rough wooden logs in bright sunlight, cutting a tobacco twist with a " +
                "knife, in front of a weathered wooden door and a crumbling wall",
            artworkSummary = "Known in English as Caipira Cutting Tobacco, Almeida Júnior's " +
                "monumental canvas uses harsh tropical sunlight and earthy textures to honor a " +
                "quiet everyday moment in the life of the caipira, the rural worker of the São " +
                "Paulo countryside.",
            artistBio = "Trained in Rio de Janeiro and Paris, José Ferraz de Almeida Júnior " +
                "returned to his native São Paulo state and became celebrated for painting " +
                "Brazilian rural life with unprecedented realism.",
        ),
        Artwork(
            id = "boating_party",
            catalogNumber = 21,
            title = "The Boating Party",
            artist = "Mary Cassatt",
            artistLifespan = "1844–1926 (United States)",
            yearPainted = "1893–1894",
            artworkType = "Impressionist boating scene in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "90 cm × 117.3 cm (35.4 in × 46.2 in)",
            movement = "Impressionism",
            museumLocation = "National Gallery of Art, Washington, D.C.",
            artistGender = "Female",
            artistNationality = "American",
            subjectCategory = "Genre scene",
            movementGroup = "Impressionism",
            mediumGroup = "Oil on canvas",
            placePainted = "Antibes, France, Europe",
            assetPath = "artworks/boating_party.jpg",
            visualDescriptors = "Rower in dark clothing seen from behind facing a woman in a sun " +
                "hat holding a child, yellow boat and pale sail against deep blue water",
            artworkSummary = "Inspired by Japanese prints, Cassatt tilts the horizon high and " +
                "uses bold flat shapes—the yellow hull, the curved oar, the white sail—to " +
                "pull the viewer into the boat.",
            artistBio = "Born in Allegheny City (now part of Pittsburgh), Mary Cassatt was the " +
                "only American to exhibit with the French Impressionists and became renowned for " +
                "intimate scenes of women and children.",
        ),
        Artwork(
            id = "shakuntala",
            catalogNumber = 22,
            title = "Shakuntala",
            artist = "Raja Ravi Varma",
            artistLifespan = "1848–1906 (India)",
            yearPainted = "1901",
            artworkType = "Indian academic narrative oil painting on canvas",
            medium = "Oil on canvas",
            dimensions = "113 cm × 85 cm (44.5 in × 33.5 in)",
            movement = "Indian Academic Realism",
            museumLocation = "Government Museum, Chennai",
            artistGender = "Male",
            artistNationality = "Indian",
            subjectCategory = "Allegory & mythology",
            movementGroup = "Academic",
            mediumGroup = "Oil on canvas",
            placePainted = "Mumbai, India, Asia",
            assetPath = "artworks/shakuntala.jpg",
            visualDescriptors = "Figure in a saffron sari seated on a rock beneath a palmyra " +
                "palm, gazing into the distance across a sunlit landscape",
            artworkSummary = "Drawn from Kalidasa's Sanskrit drama, Shakuntala sits beneath a " +
                "palmyra palm lost in thought, as Ravi Varma blends European oil technique " +
                "with Indian literature and landscape.",
            artistBio = "Raja Ravi Varma of Kilimanoor, Kerala, fused Indian subjects with " +
                "European oil painting, and his lithographic press made art affordable to " +
                "households across India.",
        ),
        Artwork(
            id = "beech_grove",
            catalogNumber = 23,
            title = "Beech Grove I",
            artist = "Gustav Klimt",
            artistLifespan = "1862–1918 (Austria)",
            yearPainted = "c. 1902",
            artworkType = "Vienna Secession landscape in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "100 cm × 100 cm (39.4 in × 39.4 in)",
            movement = "Vienna Secession (landscape)",
            museumLocation = "Galerie Neue Meister, Dresden",
            artistGender = "Male",
            artistNationality = "Austrian",
            subjectCategory = "Landscape",
            movementGroup = "Art Nouveau / Secession",
            mediumGroup = "Oil on canvas",
            placePainted = "Attersee, Austria, Europe",
            assetPath = "artworks/beech_grove.jpg",
            visualDescriptors = "Square painting of many thin gray tree trunks in a forest, the " +
                "ground covered in rust-red and orange autumn leaves",
            artworkSummary = "Klimt fills a square canvas with slender beech trunks rising from " +
                "a carpet of autumn leaves, turning the forest into a shimmering pattern.",
            artistBio = "Gustav Klimt led the Vienna Secession and is famous for golden " +
                "portraits, and for the square landscapes he painted on summer holidays.",
        ),
        Artwork(
            id = "water_lilies",
            catalogNumber = 24,
            title = "Water Lilies",
            artist = "Claude Monet",
            artistLifespan = "1840–1926 (France)",
            yearPainted = "1906",
            artworkType = "French Impressionist waterscape oil painting on canvas",
            medium = "Oil on canvas",
            dimensions = "89.9 cm × 94.1 cm (35.4 in × 37 in)",
            movement = "Impressionism",
            museumLocation = "Art Institute of Chicago, Chicago",
            artistGender = "Male",
            artistNationality = "French",
            subjectCategory = "Landscape",
            movementGroup = "Impressionism",
            mediumGroup = "Oil on canvas",
            placePainted = "Giverny, France, Europe",
            assetPath = "artworks/water_lilies.jpg",
            visualDescriptors = "Pond surface with clusters of pink and white water lilies on " +
                "green pads, floating over blue, violet, and green sky reflections with no " +
                "horizon line",
            artworkSummary = "Eliminating shoreline and sky altogether, Monet zooms onto the " +
                "mirror-like pond in his Giverny water garden so floating blossoms and inverted " +
                "cloud reflections dissolve into a tapestry of layered color.",
            artistBio = "Claude Monet's painting Impression, Sunrise gave Impressionism its " +
                "name, and he spent his last decades painting his water garden at Giverny, " +
                "pointing toward modern abstraction.",
        ),
        Artwork(
            id = "the_kiss",
            catalogNumber = 25,
            title = "The Kiss",
            artist = "Gustav Klimt",
            artistLifespan = "1862–1918 (Austria)",
            yearPainted = "1908–1909",
            artworkType = "Vienna Secession / Art Nouveau oil and gold-leaf painting on canvas",
            medium = "Oil, gold leaf, silver, and platinum on canvas",
            dimensions = "180 cm × 180 cm (71 in × 71 in)",
            movement = "Vienna Secession (Art Nouveau)",
            museumLocation = "Österreichische Galerie Belvedere, Vienna",
            artistGender = "Male",
            artistNationality = "Austrian",
            subjectCategory = "Figure (expressive)",
            movementGroup = "Art Nouveau / Secession",
            mediumGroup = "Oil on canvas",
            placePainted = "Vienna, Austria, Europe",
            assetPath = "artworks/the_kiss.jpg",
            visualDescriptors = "Embracing couple at the edge of a flower-strewn meadow, the " +
                "woman kneeling, wrapped in shimmering gold robes patterned with black-and-white " +
                "rectangles and colorful circles and flowers",
            artworkSummary = "The pinnacle of Klimt's Golden Phase, The Kiss fuses Byzantine " +
                "gold-mosaic brilliance with Vienna Secession ornament, contrasting geometric " +
                "blocks against swirling floral circles.",
            artistBio = "Austrian modernist Gustav Klimt co-founded the Vienna Secession in 1897 " +
                "to unite fine and decorative arts, and became famous for paintings shimmering " +
                "with gold leaf.",
        ),
        Artwork(
            id = "schloss_kammer",
            catalogNumber = 26,
            title = "Schloss Kammer on the Attersee III",
            artist = "Gustav Klimt",
            artistLifespan = "1862–1918 (Austria)",
            yearPainted = "1910",
            artworkType = "Viennese Art Nouveau landscape in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "110 cm × 110 cm (43.3 in × 43.3 in)",
            movement = "Viennese Art Nouveau (landscape)",
            museumLocation = "Österreichische Galerie Belvedere, Vienna",
            artistGender = "Male",
            artistNationality = "Austrian",
            subjectCategory = "Landscape",
            movementGroup = "Art Nouveau / Secession",
            mediumGroup = "Oil on canvas",
            placePainted = "Schörfling am Attersee, Austria, Europe",
            assetPath = "artworks/schloss_kammer.jpg",
            visualDescriptors = "Square painting of a yellow castle behind round green trees " +
                "with a red roof at the top, reflected in still green water below",
            artworkSummary = "Klimt painted the castle through a telescope from across a small " +
                "bay, flattening walls, trees, and reflections into a mosaic of tiny dabs of " +
                "color.",
            artistBio = "Gustav Klimt led the Vienna Secession and is famous for golden " +
                "portraits, and for the square landscapes he painted on summer holidays.",
        ),
        Artwork(
            id = "composition_vii",
            catalogNumber = 27,
            title = "Composition VII",
            artist = "Wassily Kandinsky",
            artistLifespan = "1866–1944 (Russia)",
            yearPainted = "1913",
            artworkType = "Abstract painting in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "200 cm × 300 cm (79 in × 118 in)",
            movement = "Abstract Art / Expressionism",
            museumLocation = "Tretyakov Gallery, Moscow",
            artistGender = "Male",
            artistNationality = "Russian",
            subjectCategory = "Abstract",
            movementGroup = "Abstract",
            mediumGroup = "Oil on canvas",
            placePainted = "Munich, Germany, Europe",
            assetPath = "artworks/composition_vii.jpg",
            visualDescriptors = "Wide abstract painting of swirling bright colors, black lines, " +
                "and overlapping shapes with a dark knot of forms near the center",
            artworkSummary = "Kandinsky made more than thirty studies for this huge painting, a " +
                "storm of color he hoped would move viewers the way music does.",
            artistBio = "Wassily Kandinsky gave up law to become a painter and is regarded as " +
                "one of the founders of abstract art.",
        ),
        Artwork(
            id = "several_circles",
            catalogNumber = 28,
            title = "Several Circles",
            artist = "Wassily Kandinsky",
            artistLifespan = "1866–1944 (Russia)",
            yearPainted = "1926",
            artworkType = "Abstract painting in oil on canvas",
            medium = "Oil on canvas",
            dimensions = "140.3 cm × 140.7 cm (55.3 in × 55.4 in)",
            movement = "Abstract art (Bauhaus period)",
            museumLocation = "Solomon R. Guggenheim Museum, New York",
            artistGender = "Male",
            artistNationality = "Russian",
            subjectCategory = "Abstract",
            movementGroup = "Abstract",
            mediumGroup = "Oil on canvas",
            placePainted = "Dessau, Germany, Europe",
            assetPath = "artworks/several_circles.jpg",
            visualDescriptors = "Square abstract painting of overlapping see-through colored " +
                "circles, with a large blue and black circle at the upper left, on a dark " +
                "blue-black background",
            artworkSummary = "Painted at the Bauhaus, it reduces Kandinsky's art to circles " +
                "floating like planets, the form he called the most modest, yet one that asserts " +
                "itself unconditionally.",
            artistBio = "Wassily Kandinsky gave up law to become a painter and is regarded as " +
                "one of the founders of abstract art.",
        ),
        Artwork(
            id = "american_gothic",
            catalogNumber = 29,
            title = "American Gothic",
            artist = "Grant Wood",
            artistLifespan = "1891–1942 (United States)",
            yearPainted = "1930",
            artworkType = "American Regionalist double portrait in oil on beaverboard",
            medium = "Oil on beaverboard",
            dimensions = "78 cm × 65.3 cm (30.75 in × 25.75 in)",
            movement = "American Regionalism",
            museumLocation = "Art Institute of Chicago, Chicago",
            artistGender = "Male",
            artistNationality = "American",
            subjectCategory = "Portrait",
            movementGroup = "Regionalism",
            mediumGroup = "Oil on panel",
            placePainted = "Cedar Rapids, United States, North & Central America",
            assetPath = "artworks/american_gothic.jpg",
            visualDescriptors = "Tall portrait of a stern older farmer in round glasses, a dark " +
                "jacket, and overalls, holding an upright three-pronged pitchfork, beside a " +
                "woman on the left with pulled-back hair, a white collar, and a cameo brooch, in " +
                "front of a white farmhouse with a pointed Gothic window and a red barn on the " +
                "right",
            artworkSummary = "Inspired by a cottage in Eldon, Iowa with a carpenter-Gothic " +
                "upper window, Grant Wood posed his sister Nan and his dentist as a Midwestern " +
                "farmer and his daughter, echoing vertical lines across overalls and siding.",
            artistBio = "Iowan painter Grant Wood studied Northern Renaissance masters in Europe " +
                "before returning home to champion Regionalist American craft and crisp detail.",
        ),
    )
}
