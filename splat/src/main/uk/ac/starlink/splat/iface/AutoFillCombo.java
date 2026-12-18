package uk.ac.starlink.splat.iface;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.ItemSelectable;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import javax.swing.ComboBoxModel;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import uk.ac.starlink.splat.vo.LineBrowser;
import uk.ac.starlink.splat.vo.LinesQueryPanel;
import uk.ac.starlink.splat.vo.MetadataInputParameter;
import uk.ac.starlink.splat.vo.SSAPRegResource;
import uk.ac.starlink.splat.vo.ServerPopupTable;
import uk.ac.starlink.splat.vo.SpeciesTable;
import uk.ac.starlink.splat.vo.TapQueryWithDatalink;
import uk.ac.starlink.table.ColumnInfo;
import uk.ac.starlink.table.ConcatStarTable;
import uk.ac.starlink.table.StarTable;
import uk.ac.starlink.table.StarTableFactory;
import uk.ac.starlink.table.TableFormatException;
import uk.ac.starlink.util.ContentCoding;
import uk.ac.starlink.votable.VOTableBuilder;

@SuppressWarnings("serial")
public class AutoFillCombo  extends JPanel implements ActionListener, DocumentListener {
    private static Logger logger =
        Logger.getLogger( "uk.ac.starlink.splat.iface.AutoFillCombo" );

	JTextField textf;
	JComboBox<String> matchesBox;
	LineBrowser browser;

	Boolean elementChosen=false; // true: a choice has been made in the combobox
	Boolean makeQuery=false;  // true :query database for species ; false: get list of elements. 
	String[] emptyBox= {"",""};
	
	SpeciesTable speciesTable;
	Map <String,SpeciesItem> speciesInChiKey = null;

	

	public AutoFillCombo( String label, boolean querySpecies, LineBrowser browser ) {
		
		 makeQuery= querySpecies;
		 this.browser = browser;
		 
		 GridBagConstraints gbc = new GridBagConstraints();
         gbc.anchor = GridBagConstraints.PAGE_START;
         gbc.fill = GridBagConstraints.HORIZONTAL; 
         this.setLayout(new GridBagLayout());
		
		JLabel lbl= new JLabel (label) ;
		
		textf = new JTextField( 25);
		textf.addActionListener(this);
		textf.getDocument().putProperty("owner", textf);
	    textf.getDocument().addDocumentListener( this );
	      
		JPanel panel = new JPanel();
		panel.setLayout(new BorderLayout());
		panel.add(lbl, BorderLayout.WEST);
	    panel.add(textf,  BorderLayout.CENTER);
		matchesBox = new JComboBox<String>();
		matchesBox.setMaximumSize(this.getSize());
		matchesBox.addActionListener(this);
		//matchesBox.addItemListener(this);
				
		
		gbc.gridx=0;
		gbc.gridy=0;
		
		this.add (panel, gbc);
		gbc.gridy=1;
		this.add (matchesBox, gbc);
	
		speciesTable = null;//new SpeciesTable(browser);
		
	}
	
	private void updateSpecies() {
		speciesTable = new SpeciesTable(browser);
	}
	
	private void updateCombo(ArrayList<String> results ) {
		elementChosen=false;
		matchesBox.removeAllItems();
		if (results.size()==0) {			
			matchesBox.addItem("");
			matchesBox.setSelectedItem("");
		} else {
		    matchesBox.setModel( new DefaultComboBoxModel(results.toArray()));
			matchesBox.addItem("");	    
		    matchesBox.showPopup();
	    }
		
	}
	
/*	private void updateComboSpecies(ArrayList<SpeciesItem> results ) {
		
		if (results.size()==0) {
			
			//matchesBox.removeAllItems();
			matchesBox.addItem(emptyBox);
			matchesBox.setSelectedItem("");
		} else {
		DefaultComboBoxModel<String[]> results2 = new DefaultComboBoxModel<>();

		   for (int i=0;i<results.size();i++) {
			   results2.addElement(results.get(i));
		   }
		    matchesBox.setModel(  results2 ) ;	
//		    matchesBox.setModel ( new DefaultComboBoxModel(String[2] results.toArray()));
			matchesBox.addItem(emptyBox);	    
		    matchesBox.showPopup();
	    }
		
	}
	*/
	

	
	public String getElement(  ) {

		return textf.getText();
	}
	
	public String getInChiKey() {
		if ( makeQuery ) {
			
			try {
				String spcs = textf.getText();
				if (! (spcs == null) && ! spcs.isEmpty())
					logger.info( spcs );
					SpeciesItem chosen = (SpeciesItem) speciesInChiKey.get(spcs);
					String inchik = chosen.getInchikey();
					return (speciesInChiKey.get( spcs ).getInchikey() );
			} catch ( Exception e) {
				//logger.info( "no inchiHey found");
				return "";
			}
		} else {
			
		}
		return "";
	}
	

	private void updateCombo(Map<String, SpeciesItem> results ) {
		
		speciesInChiKey = results;
		elementChosen=false;
		
	
		String [] resultList =  (results.keySet()).toArray(new String[0]);
				 
		if (results.size()==0) {
			
			//matchesBox.removeAllItems();
			matchesBox.addItem("");
			matchesBox.setSelectedItem("");
		} else {
			
		    matchesBox.setModel ( new DefaultComboBoxModel<String>( resultList));
			matchesBox.addItem("");	    
		    matchesBox.showPopup();
	    }
	
	}
   private void resetCombo()  {
		
       matchesBox.removeAllItems();
      //  elementChosen=false;
      //  matchesBox.addActionListener(this);
       // matchesBox.addItem("");
       // matchesBox.setSelectedItem("");
       textf.setText("");
       this.firePropertyChange("AutoFillCombo", true, false );

	}
	


	static class Elements {



		static final List<String> elementSymbol = Arrays.asList (new String[] {

				"H", "He", "Li", "Be", "B", "C", "N", "O", "F", "Ne", "Na", "Mg", "Al", "Si", "P", "S", "Cl", "Ar", "K",
				"Ca", "Sc", "Ti", "V", "Cr", "Mn", "Fe", "Co", "Ni", "Cu", "Zn", "Ga", "Ge", "As", "Se", "Br", "Kr", "Rb",
				"Sr", "Y", "Zr", "Nb", "Mo", "Tc", "Ru", "Rh", "Pd", "Ag", "Cd", "In", "Sn", "Sb", "Te", "I", "Xe", "Cs",
				"Ba", "La", "Ce", "Pr", "Nd", "Pm", "Sm", "Eu", "Gd", "Tb", "Dy", "Ho", "Er", "Tm", "Yb", "Lu", "Hf", "Ta",
				"W", "Re", "Os", "Ir", "Pt", "Au", "Hg", "Tl", "Pb", "Bi", "Po", "At", "Rn", "Fr", "Ra", "Ac", "Th", "Pa",
				"U", "Np", "Pu", "Am", "Cm", "Bk", "Cf", "Es", "Fm", "Md", "No", "Lr", "Rf", "Db", "Sg", "Bh", "Hs", "Mt",
				"Ds", "Rg", "Cn", "Nh", "Fl", "Mc", "Lv", "Ts", "Og"

		});

		static final List<String> elementName = Arrays.asList (new String[] {
				"Hydrogen", "Helium", "Lithium", "Beryllium", "Boron", "Carbon", "Nitrogen", "Oxygen", "Fluorine", "Neon",
				"Sodium", "Magnesium", "Aluminum", "Silicon", "Phosphorus", "Sulfur", "Chlorine", "Argon", "Potassium",
				"Calcium", "Scandium", "Titanium", "Vanadium", "Chromium", "Manganese", "Iron", "Cobalt", "Nickel",
				"Copper", "Zinc", "Gallium", "Germanium", "Arsenic", "Selenium", "Bromine", "Krypton", "Rubidium", "Strontium",
				"Yttrium", "Zirconium", "Niobium", "Molybdenum", "Technetium", "Ruthenium", "Rhodium", "Palladium", "Silver",
				"Cadmium", "Indium", "Tin", "Antimony", "Tellurium", "Iodine", "Xenon", "Cesium", "Barium", "Lanthanum",
				"Cerium", "Praseodymium", "Neodymium", "Promethium", "Samarium", "Europium", "Gadolinium", "Terbium", "Dysprosium",
				"Holmium", "Erbium", "Thulium", "Ytterbium", "Lutetium", "Hafnium", "Tantalum", "Tungsten", "Rhenium", "Osmium",
				"Iridium", "Platinum", "Gold", "Mercury", "Thallium", "Lead", "Bismuth", "Polonium", "Astatine", "Radon",
				"Francium", "Radium", "Actinium", "Thorium", "Protactinium", "Uranium", "Neptunium", "Plutonium", "Americium",
				"Curium", "Berkelium", "Californium", "Einsteinium", "Fermium", "Mendelevium", "Nobelium", "Lawrencium", 
				"Rutherfordium", "Dubnium", "Seaborgium", "Bohrium", "Hassium", "Meitnerium", "Darmstadtium", "Roentgenium",
				"Copernicium", "Nihonium", "Flerovium", "Moscovium", "Livermorium", "Tennessine", "Oganesson"
		});
		
	
		
		private static ArrayList<String> getMatches(String pref) {
			
	
			ArrayList <String> results = new ArrayList<String>();
			String prefl = pref.toLowerCase().trim();
			
			
			for (int i=0;i< elementSymbol.size(); i++) {
				String name = elementName.get(i);
				String symbol = elementSymbol.get(i);
				String result = symbol + "-" + name;
				 if (name.toLowerCase().startsWith(prefl)) {
					 results.add(result);
				 }  
				 if (symbol.toLowerCase().startsWith(prefl) && !results.contains(result)) {
					 results.add(result);
				 }
				
			}
			return  results;
			
		} // getMatches


	} // Elements
	
		
		private  Map<String,SpeciesItem>  getMatches(String pref) {
			
			//	ArrayList <String> results = new ArrayList<String>();
			Map <String, SpeciesItem> results = new HashMap<String,SpeciesItem>();
			
			//  !!!!!!!!!!! if user already edited the  line, separate name and formula and query again
			
	
			
			if (speciesTable == null) // no services selected yet
				return null;
			
			StarTable st = speciesTable.getTable(); 
			
			pref = pref.toLowerCase();
			
			for (int i = 0; i < st.getRowCount(); i++) {  // Loop through the rows						
		        // name, formula, inchikey
				int nameIndex = speciesTable.getNameIndex();
				int formulaIndex = speciesTable.getFormulaIndex();
				int inchikeyIndex = speciesTable.getInchiKeyIndex();
				
				try {
					String name = ((String) st.getCell(i,nameIndex)).toLowerCase();
					String formula = (String) st.getCell(i,formulaIndex) ;
					String inchikey = (String) st.getCell(i,inchikeyIndex);
					
					boolean nameMatch=false;
					boolean formulaMatch=false;
					
					if ( name != null && ! name.isEmpty() )
					    nameMatch = name.startsWith(pref);
					if (formula != null && !formula.isEmpty())
						formulaMatch = formula.equalsIgnoreCase(pref);

			        if (nameMatch || formulaMatch) {
			           
			        	SpeciesItem species = new SpeciesItem();
			        	species.setName( (String) st.getCell(i,nameIndex) );
			        	species.setFormula( (String) st.getCell(i,formulaIndex) );
			        	species.setInchikey( (String) st.getCell(i,inchikeyIndex) );
			
			        	results.put( species.getKey(), species);
			        }
				
				} catch (IOException e) {
					
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			
			}
			
			return  results;
			
		} // getMatches
		
	static class SpeciesItem {
		
		String name;
		String formula;
		String inchikey;
			
		public SpeciesItem () {
			name = "";
			formula= "";
			inchikey= "";
		}
			
		public String getName() {
			return name;
		}
		public void setName ( String speciesname ) {				
			name = speciesname;
		}
		public String getFormula() {
			return formula;
		}
		public void setFormula ( String speciesformula ) {
			formula = speciesformula;
		}
		public String getInchikey() { 
			return inchikey;
		}
		public void setInchikey ( String speciesinchikey ) {
			inchikey = speciesinchikey;
		}
		public String getKey() {
			return(String.format("%s  [ %s ]", name, formula));
		}
			
	}//SpeciesItem

	
	@Override
	public void insertUpdate(DocumentEvent e) {
		
		updateAction(e);		
		
	}

	@Override
	public void removeUpdate(DocumentEvent e) {
		//if (! elementChosen)
			if (textf.getText().isEmpty() )
				resetCombo();
	//	else 
			updateAction(e);
		
	}

	@Override
	public void changedUpdate(DocumentEvent e) {		
		updateAction(e);

	}
  
	protected void updateAction(DocumentEvent e) {
		

		  ArrayList<String> result = new ArrayList<String>();
		  Map<String, SpeciesItem> resultMap;
		  Object owner = e.getDocument().getProperty("owner");
		  if(owner != null && owner.getClass() == JTextField.class) {
			  String text = textf.getText();
			  if ( text != null && ! text.isEmpty() ) {
				  if ( makeQuery ) {					  
					  if (! elementChosen )
						try {
							 // did not select new combobox element
							resultMap = getMatches(text); 
							if (resultMap == null)
								return;
							updateCombo(resultMap);
				
						} catch (Exception e1) {
							// TODO Auto-generated catch block
							e1.printStackTrace();
						}
					else {
						  elementChosen=false;
					  }

				  } else {
					  try {
						  result = Elements.getMatches(text);
					  }
					  catch (Exception e1) {

						  return;
					  }					  
					  updateCombo(result);
					 
				  }
			
			  }
			  			 
			//  else
			//	  matchesBox.removeAllItems();
	      
	      }
		  
	}
	


	@Override
	public void actionPerformed(ActionEvent e) {
		
		logger.info( "changeselection");

		if (e.getSource() == matchesBox) {
			try {
				
				String chosen = (String) matchesBox.getSelectedItem();
				if (chosen == null) 
					chosen="";
				if (!chosen.isEmpty())
				   elementChosen=true;
				else 
				   elementChosen = false;
				textf.setText( chosen);
				
				
			} catch (Exception ex) {}
		}
		this.firePropertyChange("AutoFillCombo", true, false );


	}
	
	  public void onSelectionChanged(boolean changed) {
			System.out.println("CHANGEDSELECTION");
	        updateSpecies();
	  }

/*	@Override
	public void propertyChange(PropertyChangeEvent pvt) {
		if (pvt.getPropertyName().equals("selectionChanged")) {
			System.out.println("CHANGEDSELECTION");
            updateSpecies();
        }
		
	}*/

/*	@Override
	public void itemStateChanged(ItemEvent e) {
		int state = e.getStateChange();
		System.out.println((state == ItemEvent.SELECTED) ? "Selected" : "Deselected");
		System.out.println("Item: " + e.getItem());
		ItemSelectable is = e.getItemSelectable();
		Object [] selected =   is.getSelectedObjects();
		if (selected.length > 0) {
			String sel = selected[0].toString();
			System.out.println(", Selected: " + sel);
			textf.setText(sel);
		}	        
	}
*/

}

