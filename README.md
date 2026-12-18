# Modular Monolith
Modular Monolith is a PhpStorm plugin for PHP projects organized into modules. Since PHP does not provide package-level visibility modifiers (everything is public), this plugin helps developers identify the module they are working in and detect imports that violate module boundaries.

## Features
### Module banner
The plugin displays a banner above the editor showing the current module's name. The banner is displayed only for files located within the configured `root_dir`.

Each module is assigned a stable color based on its name. Custom colors can be configured in the project configuration. Text color is automatically adjusted to ensure readability.

![Module banner with the module name and Contracts link](images/module-banner.png)

### Import validation
Imports of classes that violate the rules are highlighted in red. The inspection message provides details about the violation.

![Forbidden imports highlighted in red with a module boundary violation message](images/import-validation.png)

### Module errors panel
The panel scans the configured module directories and displays all detected violations. Results are sorted by file path and line number. You can also export the list of violations to a TXT file.

To open the panel, go to **View → Tool Windows → Modular Monolith**, then click **Refresh** to scan the modules.

![Module errors panel listing import violations across modules](images/module-errors-panel.png)

## Building and publishing

Requires JDK 25. The build downloads PhpStorm 2026.3 by default and targets PhpStorm 2026.3.

```sh
./gradlew test buildPlugin verifyPlugin
```

The plugin ZIP is generated in `build/distributions/`. To build against an installed IDE, pass `-PlocalIdePath=/Applications/PhpStorm.app`.

## Configuration
Create a `modular-monolith.jsonc` file in the root directory of your project.

Without this configuration file, the module banner and import validation remain inactive.

Example configuration
```jsonc
{
  // Directory containing module folders
  "root_dir": "src/Module",

  // Public contracts of each module
  "contract_dir": "src/Module/<module>/API",

  // These modules make all their classes available
  "shared_modules": ["Shared"],

  // Optional colors; other modules keep their automatic colors
  "colors": {
    "Module1": "#4A90D9",
    "Module2": "#7850A0",
  }
}
```

### Options

| Option | Description | Required |
| --- | --- | --- |
| `root_dir` | Directory containing modules. The first directory below this path determines the module name. | Yes |
| `contract_dir` | Location of each module's contracts. The `<module>` placeholder is replaced with the module name. | Yes |
| `shared_modules` | List of modules whose entire contents are accessible to other modules. | No |
| `colors` | Mapping of module names to custom colors in `#RRGGBB` format. | No |

