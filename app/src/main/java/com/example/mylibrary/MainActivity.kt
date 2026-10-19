package com.example.mylibrary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.mylibrary.ui.theme.MyLibraryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyLibraryTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MyLibraryScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyLibraryScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Nagłówek "MyLibrary"
        Text(text = "TWOJA KOLEKCJA", fontSize = 12.sp, color = MaterialTheme.colorScheme.secondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = "MyLibrary", fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Button(onClick = { /* Tutaj w przyszłości zrobimy przejście do Dodaj Książkę */ }) {
                Text("+")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Pasek wyszukiwania
        OutlinedTextField(
            value = "",
            onValueChange = {},
            placeholder = { Text("Szukaj w swojej bibliotece") },
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text(text = "Twoja półka", fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(8.dp))

        // Lista książek
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(3) { // Wyświetli 3 przykładowe karty z książkami
                BookCardMock()
            }
        }
    }
}

@Composable
fun BookCardMock() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            // Miejsce na okładkę (szary kwadrat jako placeholder)
            Surface(
                modifier = Modifier.size(80.dp, 120.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {}

            Spacer(modifier = Modifier.width(16.dp))

            Column {
                Text(text = "Biblioteka o północy", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(text = "Matt Haig", fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "• Czytam", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
    }
}