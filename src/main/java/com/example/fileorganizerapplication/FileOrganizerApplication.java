package com.example.fileorganizerapplication;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import gui.MainFrame;

@SpringBootApplication
public class FileOrganizerApplication {

	public static void main(String[] args) {

		SpringApplication app = new SpringApplication(FileOrganizerApplication.class);
		app.setHeadless(false); // ⬅ FONTOS: engedélyezi a GUI-t
		app.run(args);

		javax.swing.SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
	}

}
